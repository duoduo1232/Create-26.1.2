package com.simibubi.create.foundation.capability;

import java.util.function.BiFunction;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Bidirectional adapter between Create's IItemHandler/IFluidHandler internals
 * and NeoForge 26.1.2 Transfer API (Capabilities.Item / Capabilities.Fluid).
 */
public final class CreateLegacyCaps {
	private CreateLegacyCaps() {}

	@Nullable
	public static IItemHandler getItemHandler(Level level, BlockPos pos, @Nullable Direction side) {
		ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, side);
		return handler != null ? wrap(handler) : null;
	}

	@Nullable
	public static IFluidHandler getFluidHandler(Level level, BlockPos pos, @Nullable Direction side) {
		ResourceHandler<FluidResource> handler = level.getCapability(Capabilities.Fluid.BLOCK, pos, side);
		return handler != null ? wrapFluid(handler) : null;
	}

	@Nullable
	public static IFluidHandlerItem getFluidHandlerItem(ItemStack stack) {
		if (stack.isEmpty()) return null;
		ItemAccess access = ItemAccess.forStack(stack);
		ResourceHandler<FluidResource> handler = access.getCapability(Capabilities.Fluid.ITEM);
		return handler != null ? new ResourceHandlerAsFluidHandlerItem(handler, stack) : null;
	}

	public static boolean hasFluidHandlerItem(ItemStack stack) {
		return !stack.isEmpty() && ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM) != null;
	}

	public static <T extends BlockEntity> ICapabilityProvider<T, @Nullable Direction, ResourceHandler<ItemResource>> adaptItem(
		BiFunction<T, @Nullable Direction, @Nullable IItemHandler> fn) {
		return (be, side) -> {
			IItemHandler h = fn.apply(be, side);
			return h != null ? toItemResourceHandler(h) : null;
		};
	}

	public static <T extends BlockEntity> ICapabilityProvider<T, @Nullable Direction, ResourceHandler<FluidResource>> adaptFluid(
		BiFunction<T, @Nullable Direction, @Nullable IFluidHandler> fn) {
		return (be, side) -> {
			IFluidHandler h = fn.apply(be, side);
			return h != null ? toFluidResourceHandler(h) : null;
		};
	}

	public static ResourceHandler<ItemResource> toItemResourceHandler(IItemHandler legacy) {
		return new ItemHandlerAsResourceHandler(legacy);
	}

	public static ResourceHandler<FluidResource> toFluidResourceHandler(IFluidHandler legacy) {
		return new FluidHandlerAsResourceHandler(legacy);
	}

	public static IItemHandler wrap(ResourceHandler<ItemResource> handler) {
		return new ResourceHandlerAsItemHandler(handler);
	}

	public static IFluidHandler wrapFluid(ResourceHandler<FluidResource> handler) {
		return new ResourceHandlerAsFluidHandler(handler);
	}

	private static final class ResourceHandlerAsFluidHandlerItem implements IFluidHandlerItem {
		private final ItemStack container;
		private final ResourceHandlerAsFluidHandler base;

		private ResourceHandlerAsFluidHandlerItem(ResourceHandler<FluidResource> delegate, ItemStack container) {
			this.container = container;
			this.base = new ResourceHandlerAsFluidHandler(delegate);
		}

		@Override public ItemStack getContainer() { return container; }
		@Override public int getTanks() { return base.getTanks(); }
		@Override public FluidStack getFluidInTank(int tank) { return base.getFluidInTank(tank); }
		@Override public int getTankCapacity(int tank) { return base.getTankCapacity(tank); }
		@Override public boolean isFluidValid(int tank, FluidStack stack) { return base.isFluidValid(tank, stack); }
		@Override public int fill(FluidStack resource, FluidAction action) { return base.fill(resource, action); }
		@Override public FluidStack drain(FluidStack resource, FluidAction action) { return base.drain(resource, action); }
		@Override public FluidStack drain(int maxDrain, FluidAction action) { return base.drain(maxDrain, action); }
	}

	private record ResourceHandlerAsItemHandler(ResourceHandler<ItemResource> delegate) implements IItemHandler {
		@Override
		public int getSlots() {
			return delegate.size();
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			ItemResource res = delegate.getResource(slot);
			int amt = delegate.getAmountAsInt(slot);
			return res.isEmpty() || amt <= 0 ? ItemStack.EMPTY : res.toStack(amt);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (stack.isEmpty()) return ItemStack.EMPTY;
			try (Transaction tx = Transaction.openRoot()) {
				int inserted = delegate.insert(slot, ItemResource.of(stack), stack.getCount(), tx);
				if (!simulate) tx.commit();
				if (inserted >= stack.getCount()) return ItemStack.EMPTY;
				ItemStack rem = stack.copy();
				rem.shrink(inserted);
				return rem;
			}
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (amount <= 0) return ItemStack.EMPTY;
			ItemResource res = delegate.getResource(slot);
			if (res.isEmpty()) return ItemStack.EMPTY;
			try (Transaction tx = Transaction.openRoot()) {
				int extracted = delegate.extract(slot, res, amount, tx);
				if (!simulate) tx.commit();
				return extracted > 0 ? res.toStack(extracted) : ItemStack.EMPTY;
			}
		}

		@Override
		public int getSlotLimit(int slot) {
			return delegate.getCapacityAsInt(slot, delegate.getResource(slot));
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return stack.isEmpty() || delegate.isValid(slot, ItemResource.of(stack));
		}
	}

	private static final class ItemHandlerAsResourceHandler implements ResourceHandler<ItemResource> {
		private final IItemHandler delegate;
		private final SnapshotJournal<Runnable> journal = new SnapshotJournal<>() {
			@Override
			protected Runnable createSnapshot() {
				return () -> {};
			}

			@Override
			protected void revertToSnapshot(Runnable undo) {
				undo.run();
			}
		};

		private ItemHandlerAsResourceHandler(IItemHandler delegate) {
			this.delegate = delegate;
		}

		@Override
		public int size() {
			return delegate.getSlots();
		}

		@Override
		public ItemResource getResource(int index) {
			ItemStack stack = delegate.getStackInSlot(index);
			return stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack);
		}

		@Override
		public long getAmountAsLong(int index) {
			return delegate.getStackInSlot(index).getCount();
		}

		@Override
		public long getCapacityAsLong(int index, ItemResource resource) {
			return delegate.getSlotLimit(index);
		}

		@Override
		public boolean isValid(int index, ItemResource resource) {
			return resource.isEmpty() || delegate.isItemValid(index, resource.toStack(1));
		}

		@Override
		public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
			if (resource.isEmpty() || amount <= 0) return 0;
			ItemStack rem = delegate.insertItem(index, resource.toStack(amount), false);
			int inserted = amount - rem.getCount();
			if (inserted > 0) {
				SnapshotJournal<Integer> txUndo = new SnapshotJournal<>() {
					@Override
					protected Integer createSnapshot() {
						return inserted;
					}

					@Override
					protected void revertToSnapshot(Integer toUndo) {
						delegate.extractItem(index, toUndo, false);
					}
				};
				txUndo.updateSnapshots(transaction);
			}
			return inserted;
		}

		@Override
		public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
			if (resource.isEmpty() || amount <= 0) return 0;
			ItemStack sim = delegate.extractItem(index, amount, true);
			if (sim.isEmpty() || !ItemResource.of(sim).equals(resource)) return 0;
			ItemStack taken = delegate.extractItem(index, sim.getCount(), false);
			int count = taken.getCount();
			if (count > 0) {
				SnapshotJournal<ItemStack> txUndo = new SnapshotJournal<>() {
					@Override
					protected ItemStack createSnapshot() {
						return taken.copy();
					}

					@Override
					protected void revertToSnapshot(ItemStack toUndo) {
						delegate.insertItem(index, toUndo, false);
					}
				};
				txUndo.updateSnapshots(transaction);
			}
			return count;
		}
	}

	private record ResourceHandlerAsFluidHandler(ResourceHandler<FluidResource> delegate) implements IFluidHandler {
		@Override
		public int getTanks() {
			return delegate.size();
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			FluidResource res = delegate.getResource(tank);
			int amt = delegate.getAmountAsInt(tank);
			return res.isEmpty() || amt <= 0 ? FluidStack.EMPTY : res.toStack(amt);
		}

		@Override
		public int getTankCapacity(int tank) {
			return delegate.getCapacityAsInt(tank, delegate.getResource(tank));
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return stack.isEmpty() || delegate.isValid(tank, FluidResource.of(stack));
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (resource.isEmpty()) return 0;
			try (Transaction tx = Transaction.openRoot()) {
				int filled = delegate.insert(FluidResource.of(resource), resource.getAmount(), tx);
				if (action.execute()) tx.commit();
				return filled;
			}
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty()) return FluidStack.EMPTY;
			FluidResource res = FluidResource.of(resource);
			try (Transaction tx = Transaction.openRoot()) {
				int drained = delegate.extract(res, resource.getAmount(), tx);
				if (action.execute()) tx.commit();
				return drained > 0 ? res.toStack(drained) : FluidStack.EMPTY;
			}
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			if (maxDrain <= 0) return FluidStack.EMPTY;
			for (int i = 0; i < delegate.size(); i++) {
				FluidResource res = delegate.getResource(i);
				if (res.isEmpty()) continue;
				try (Transaction tx = Transaction.openRoot()) {
					int drained = delegate.extract(i, res, maxDrain, tx);
					if (drained > 0) {
						if (action.execute()) tx.commit();
						return res.toStack(drained);
					}
				}
			}
			return FluidStack.EMPTY;
		}
	}

	private static final class FluidHandlerAsResourceHandler implements ResourceHandler<FluidResource> {
		private final IFluidHandler delegate;

		private FluidHandlerAsResourceHandler(IFluidHandler delegate) {
			this.delegate = delegate;
		}

		@Override
		public int size() {
			return delegate.getTanks();
		}

		@Override
		public FluidResource getResource(int index) {
			FluidStack stack = delegate.getFluidInTank(index);
			return stack.isEmpty() ? FluidResource.EMPTY : FluidResource.of(stack);
		}

		@Override
		public long getAmountAsLong(int index) {
			return delegate.getFluidInTank(index).getAmount();
		}

		@Override
		public long getCapacityAsLong(int index, FluidResource resource) {
			return delegate.getTankCapacity(index);
		}

		@Override
		public boolean isValid(int index, FluidResource resource) {
			return resource.isEmpty() || delegate.isFluidValid(index, resource.toStack(1));
		}

		@Override
		public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
			if (resource.isEmpty() || amount <= 0) return 0;
			int filled = delegate.fill(resource.toStack(amount), IFluidHandler.FluidAction.EXECUTE);
			if (filled > 0) {
				SnapshotJournal<FluidStack> txUndo = new SnapshotJournal<>() {
					@Override
					protected FluidStack createSnapshot() {
						return resource.toStack(filled);
					}

					@Override
					protected void revertToSnapshot(FluidStack toUndo) {
						delegate.drain(toUndo, IFluidHandler.FluidAction.EXECUTE);
					}
				};
				txUndo.updateSnapshots(transaction);
			}
			return filled;
		}

		@Override
		public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
			if (resource.isEmpty() || amount <= 0) return 0;
			FluidStack taken = delegate.drain(resource.toStack(amount), IFluidHandler.FluidAction.EXECUTE);
			int amt = taken.getAmount();
			if (amt > 0) {
				SnapshotJournal<FluidStack> txUndo = new SnapshotJournal<>() {
					@Override
					protected FluidStack createSnapshot() {
						return taken.copy();
					}

					@Override
					protected void revertToSnapshot(FluidStack toUndo) {
						delegate.fill(toUndo, IFluidHandler.FluidAction.EXECUTE);
					}
				};
				txUndo.updateSnapshots(transaction);
			}
			return amt;
		}
	}
}
