package com.simibubi.create.foundation.capability;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.fluid.CombinedTankWrapper;
import com.simibubi.create.foundation.item.SmartInventory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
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
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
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
		ItemStacksResourceHandler holder = new ItemStacksResourceHandler(
			NonNullList.of(ItemStack.EMPTY, stack.copy(), ItemStack.EMPTY));
		ItemAccess access = ItemAccess.forHandlerIndex(holder, 0).oneByOne();
		ResourceHandler<FluidResource> handler = access.getCapability(Capabilities.Fluid.ITEM);
		return handler != null ? new ResourceHandlerAsFluidHandlerItem(handler, access) : null;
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
		if (legacy instanceof ResourceHandlerAsItemHandler(ResourceHandler<ItemResource> delegate)) {
			return delegate;
		}
		return new ItemHandlerAsResourceHandler(legacy);
	}

	public static ResourceHandler<FluidResource> toFluidResourceHandler(IFluidHandler legacy) {
		if (legacy instanceof ResourceHandlerAsFluidHandler(ResourceHandler<FluidResource> delegate)) {
			return delegate;
		}
		return new FluidHandlerAsResourceHandler(legacy);
	}

	public static IItemHandler wrap(ResourceHandler<ItemResource> handler) {
		if (handler instanceof ItemHandlerAsResourceHandler itemHandler) {
			return itemHandler.delegate;
		}
		return new ResourceHandlerAsItemHandler(handler);
	}

	public static IFluidHandler wrapFluid(ResourceHandler<FluidResource> handler) {
		if (handler instanceof FluidHandlerAsResourceHandler fluidHandler) {
			return fluidHandler.delegate;
		}
		return new ResourceHandlerAsFluidHandler(handler);
	}

	@SuppressWarnings("deprecation")
	private static Transaction openTransaction() {
		return Transaction.open(Transaction.getCurrentOpenedTransaction());
	}

	private static final class ResourceHandlerAsFluidHandlerItem implements IFluidHandlerItem {
		private final ItemAccess access;
		private final ResourceHandlerAsFluidHandler base;

		private ResourceHandlerAsFluidHandlerItem(ResourceHandler<FluidResource> delegate, ItemAccess access) {
			this.access = access;
			this.base = new ResourceHandlerAsFluidHandler(delegate);
		}

		@Override
		public ItemStack getContainer() {
			ItemResource res = access.getResource();
			int amt = access.getAmount();
			return res.isEmpty() || amt <= 0 ? ItemStack.EMPTY : res.toStack(amt);
		}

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
			try (Transaction tx = openTransaction()) {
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
			try (Transaction tx = openTransaction()) {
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
		private enum OpType {
			INSERT, EXTRACT
		}

		private record ItemOp(OpType type, int index, ItemStack stack, int amount) {}

		private record Snapshot(Map<Integer, ItemStack> stagedSlots, List<ItemOp> pendingOps) {}

		private final IItemHandler delegate;
		private final Map<Integer, ItemStack> stagedSlots = new HashMap<>();
		private final List<ItemOp> pendingOps = new ArrayList<>();

		private final SnapshotJournal<Snapshot> journal = new SnapshotJournal<>() {
			@Override
			protected Snapshot createSnapshot() {
				Map<Integer, ItemStack> copiedSlots = new HashMap<>(stagedSlots.size());
				for (Map.Entry<Integer, ItemStack> entry : stagedSlots.entrySet()) {
					copiedSlots.put(entry.getKey(), entry.getValue().copy());
				}
				return new Snapshot(copiedSlots, new ArrayList<>(pendingOps));
			}

			@Override
			protected void revertToSnapshot(Snapshot snapshot) {
				stagedSlots.clear();
				for (Map.Entry<Integer, ItemStack> entry : snapshot.stagedSlots().entrySet()) {
					stagedSlots.put(entry.getKey(), entry.getValue().copy());
				}
				pendingOps.clear();
				pendingOps.addAll(snapshot.pendingOps());
			}

			@Override
			protected void onRootCommit(Snapshot originalState) {
				List<ItemOp> opsToApply = new ArrayList<>(pendingOps);
				stagedSlots.clear();
				pendingOps.clear();
				for (ItemOp op : opsToApply) {
					if (op.type() == OpType.INSERT) {
						delegate.insertItem(op.index(), op.stack().copy(), false);
					} else {
						delegate.extractItem(op.index(), op.amount(), false);
					}
				}
			}
		};

		private ItemHandlerAsResourceHandler(IItemHandler delegate) {
			this.delegate = delegate;
		}

		private ItemStack getVirtualStack(int index) {
			if (journal.isInTransaction() && stagedSlots.containsKey(index)) {
				return stagedSlots.get(index);
			}
			return delegate.getStackInSlot(index);
		}

		@Override
		public int size() {
			return delegate.getSlots();
		}

		@Override
		public ItemResource getResource(int index) {
			if (index < 0 || index >= size()) return ItemResource.EMPTY;
			ItemStack stack = getVirtualStack(index);
			return stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack);
		}

		@Override
		public long getAmountAsLong(int index) {
			if (index < 0 || index >= size()) return 0;
			return getVirtualStack(index).getCount();
		}

		@Override
		public long getCapacityAsLong(int index, ItemResource resource) {
			if (index < 0 || index >= size()) return 0;
			if (!resource.isEmpty() && !isValid(index, resource)) return 0;
			return delegate.getSlotLimit(index);
		}

		@Override
		public boolean isValid(int index, ItemResource resource) {
			if (index < 0 || index >= size()) return false;
			return resource.isEmpty() || delegate.isItemValid(index, resource.toStack(1));
		}

		@Override
		public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
			if (index < 0 || index >= size() || resource.isEmpty() || amount <= 0) return 0;

			boolean staged = journal.isInTransaction() && stagedSlots.containsKey(index);
			ItemStack virtual = getVirtualStack(index);
			if (!virtual.isEmpty() && !ItemResource.of(virtual).equals(resource)) {
				return 0;
			}

			int inserted;
			if (!staged) {
				ItemStack rem = delegate.insertItem(index, resource.toStack(amount), true);
				inserted = amount - rem.getCount();
			} else {
				if (delegate instanceof SmartInventory smartInv && !smartInv.isInsertionAllowed()) {
					return 0;
				}
				ItemStack real = delegate.getStackInSlot(index);
				if (real.isEmpty() || (ItemResource.of(real).equals(resource) && real.getCount() <= virtual.getCount())) {
					int alreadyAdded = virtual.getCount() - real.getCount();
					int probeAmount = alreadyAdded + amount;
					ItemStack rem = delegate.insertItem(index, resource.toStack(probeAmount), true);
					int totalAccepted = probeAmount - rem.getCount();
					inserted = Math.max(0, totalAccepted - alreadyAdded);
				} else {
					if (!delegate.isItemValid(index, resource.toStack(1))) {
						return 0;
					}
					int limit = Math.min(delegate.getSlotLimit(index), resource.getMaxStackSize());
					int room = Math.max(0, limit - virtual.getCount());
					inserted = Math.min(amount, room);
				}
			}

			if (inserted <= 0) return 0;

			journal.updateSnapshots(transaction);
			ItemStack updated = virtual.isEmpty()
				? resource.toStack(inserted)
				: virtual.copyWithCount(virtual.getCount() + inserted);
			stagedSlots.put(index, updated);
			pendingOps.add(new ItemOp(OpType.INSERT, index, resource.toStack(inserted), inserted));
			return inserted;
		}

		@Override
		public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
			if (index < 0 || index >= size() || resource.isEmpty() || amount <= 0) return 0;

			boolean staged = journal.isInTransaction() && stagedSlots.containsKey(index);
			ItemStack virtual = getVirtualStack(index);
			if (virtual.isEmpty() || !ItemResource.of(virtual).equals(resource)) {
				return 0;
			}

			int extracted;
			if (!staged) {
				ItemStack sim = delegate.extractItem(index, amount, true);
				if (sim.isEmpty() || !ItemResource.of(sim).equals(resource)) {
					return 0;
				}
				extracted = Math.min(sim.getCount(), virtual.getCount());
			} else {
				if (delegate instanceof SmartInventory smartInv && !smartInv.isExtractionAllowed()) {
					return 0;
				}
				ItemStack real = delegate.getStackInSlot(index);
				if (!real.isEmpty()) {
					ItemStack probe = delegate.extractItem(index, 1, true);
					if (probe.isEmpty()) {
						return 0;
					}
				}
				extracted = Math.min(amount, virtual.getCount());
			}

			if (extracted <= 0) return 0;

			journal.updateSnapshots(transaction);
			int remaining = virtual.getCount() - extracted;
			stagedSlots.put(index, remaining > 0 ? virtual.copyWithCount(remaining) : ItemStack.EMPTY);
			pendingOps.add(new ItemOp(OpType.EXTRACT, index, ItemStack.EMPTY, extracted));
			return extracted;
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
			try (Transaction tx = openTransaction()) {
				int filled = delegate.insert(FluidResource.of(resource), resource.getAmount(), tx);
				if (action.execute()) tx.commit();
				return filled;
			}
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty()) return FluidStack.EMPTY;
			FluidResource res = FluidResource.of(resource);
			try (Transaction tx = openTransaction()) {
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
				try (Transaction tx = openTransaction()) {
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
		private enum OpType {
			INSERT, EXTRACT
		}

		private record FluidOp(OpType type, int index, FluidStack fluid) {}

		private record Snapshot(Map<Integer, FluidStack> stagedTanks, List<FluidOp> pendingOps) {}

		private final IFluidHandler delegate;
		private final Map<Integer, FluidStack> stagedTanks = new HashMap<>();
		private final List<FluidOp> pendingOps = new ArrayList<>();

		private final SnapshotJournal<Snapshot> journal = new SnapshotJournal<>() {
			@Override
			protected Snapshot createSnapshot() {
				Map<Integer, FluidStack> copiedTanks = new HashMap<>(stagedTanks.size());
				for (Map.Entry<Integer, FluidStack> entry : stagedTanks.entrySet()) {
					copiedTanks.put(entry.getKey(), entry.getValue().copy());
				}
				return new Snapshot(copiedTanks, new ArrayList<>(pendingOps));
			}

			@Override
			protected void revertToSnapshot(Snapshot snapshot) {
				stagedTanks.clear();
				for (Map.Entry<Integer, FluidStack> entry : snapshot.stagedTanks().entrySet()) {
					stagedTanks.put(entry.getKey(), entry.getValue().copy());
				}
				pendingOps.clear();
				pendingOps.addAll(snapshot.pendingOps());
			}

			@Override
			protected void onRootCommit(Snapshot originalState) {
				List<FluidOp> opsToApply = new ArrayList<>(pendingOps);
				stagedTanks.clear();
				pendingOps.clear();
				for (FluidOp op : opsToApply) {
					if (delegate instanceof CombinedTankWrapper combined) {
						if (op.type() == OpType.INSERT) {
							combined.fillTank(op.index(), op.fluid().copy(), IFluidHandler.FluidAction.EXECUTE);
						} else {
							combined.drainTank(op.index(), op.fluid().copy(), IFluidHandler.FluidAction.EXECUTE);
						}
					} else {
						if (op.type() == OpType.INSERT) {
							delegate.fill(op.fluid().copy(), IFluidHandler.FluidAction.EXECUTE);
						} else {
							delegate.drain(op.fluid().copy(), IFluidHandler.FluidAction.EXECUTE);
						}
					}
				}
			}
		};

		private FluidHandlerAsResourceHandler(IFluidHandler delegate) {
			this.delegate = delegate;
		}

		private FluidStack getVirtualFluid(int index) {
			if (journal.isInTransaction() && stagedTanks.containsKey(index)) {
				return stagedTanks.get(index);
			}
			return delegate.getFluidInTank(index);
		}

		@Override
		public int size() {
			return delegate.getTanks();
		}

		@Override
		public FluidResource getResource(int index) {
			if (index < 0 || index >= size()) return FluidResource.EMPTY;
			FluidStack stack = getVirtualFluid(index);
			return stack.isEmpty() ? FluidResource.EMPTY : FluidResource.of(stack);
		}

		@Override
		public long getAmountAsLong(int index) {
			if (index < 0 || index >= size()) return 0;
			return getVirtualFluid(index).getAmount();
		}

		@Override
		public long getCapacityAsLong(int index, FluidResource resource) {
			if (index < 0 || index >= size()) return 0;
			if (!resource.isEmpty() && !isValid(index, resource)) return 0;
			return delegate.getTankCapacity(index);
		}

		@Override
		public boolean isValid(int index, FluidResource resource) {
			if (index < 0 || index >= size()) return false;
			return resource.isEmpty() || delegate.isFluidValid(index, resource.toStack(1));
		}

		@Override
		public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
			if (index < 0 || index >= size() || resource.isEmpty() || amount <= 0) return 0;
			if (!delegate.isFluidValid(index, resource.toStack(1))) return 0;

			FluidStack virtual = getVirtualFluid(index);
			if (!virtual.isEmpty() && !FluidResource.of(virtual).equals(resource)) {
				return 0;
			}

			int capacity = delegate.getTankCapacity(index);
			int room = Math.max(0, capacity - virtual.getAmount());
			if (room <= 0) return 0;

			int toFill = Math.min(amount, room);
			boolean staged = journal.isInTransaction() && stagedTanks.containsKey(index);
			int filled;

			if (delegate instanceof CombinedTankWrapper combined) {
				if (!combined.canInsertTank(index)) return 0;
				FluidStack probe = resource.toStack(toFill);
				if (combined.isVarietyBlocked(index, probe, this::getVirtualFluid)) return 0;
				if (!staged) {
					filled = combined.fillTank(index, probe, IFluidHandler.FluidAction.SIMULATE);
				} else {
					FluidStack real = delegate.getFluidInTank(index);
					if (real.isEmpty() || (FluidResource.of(real).equals(resource) && real.getAmount() <= virtual.getAmount())) {
						int alreadyAdded = virtual.getAmount() - real.getAmount();
						int totalProbe = alreadyAdded + toFill;
						int totalAccepted = combined.fillTank(index, resource.toStack(totalProbe), IFluidHandler.FluidAction.SIMULATE);
						filled = Math.max(0, totalAccepted - alreadyAdded);
					} else {
						filled = toFill;
					}
				}
			} else {
				if (!staged) {
					int sim = delegate.fill(resource.toStack(toFill), IFluidHandler.FluidAction.SIMULATE);
					filled = Math.min(sim, toFill);
				} else {
					FluidStack real = delegate.getFluidInTank(index);
					if (real.isEmpty() || (FluidResource.of(real).equals(resource) && real.getAmount() < capacity)) {
						int probe = delegate.fill(resource.toStack(1), IFluidHandler.FluidAction.SIMULATE);
						if (probe <= 0) return 0;
					}
					filled = toFill;
				}
			}

			filled = Math.min(filled, room);
			if (filled <= 0) return 0;

			journal.updateSnapshots(transaction);
			FluidStack updated = virtual.isEmpty()
				? resource.toStack(filled)
				: virtual.copyWithAmount(virtual.getAmount() + filled);
			stagedTanks.put(index, updated);
			pendingOps.add(new FluidOp(OpType.INSERT, index, resource.toStack(filled)));
			return filled;
		}

		@Override
		public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
			if (index < 0 || index >= size() || resource.isEmpty() || amount <= 0) return 0;

			FluidStack virtual = getVirtualFluid(index);
			if (virtual.isEmpty() || !FluidResource.of(virtual).equals(resource)) {
				return 0;
			}

			int toDrain = Math.min(amount, virtual.getAmount());
			boolean staged = journal.isInTransaction() && stagedTanks.containsKey(index);
			int drained;

			if (delegate instanceof CombinedTankWrapper combined) {
				if (!combined.canExtractTank(index)) return 0;
				if (!staged) {
					FluidStack sim = combined.drainTank(index, resource.toStack(toDrain), IFluidHandler.FluidAction.SIMULATE);
					drained = Math.min(sim.getAmount(), toDrain);
				} else {
					drained = toDrain;
				}
			} else {
				if (!staged) {
					FluidStack sim = delegate.drain(resource.toStack(toDrain), IFluidHandler.FluidAction.SIMULATE);
					drained = Math.min(sim.getAmount(), toDrain);
				} else {
					FluidStack real = delegate.getFluidInTank(index);
					if (!real.isEmpty() && FluidResource.of(real).equals(resource)) {
						FluidStack probe = delegate.drain(resource.toStack(1), IFluidHandler.FluidAction.SIMULATE);
						if (probe.isEmpty()) return 0;
					}
					drained = toDrain;
				}
			}

			if (drained <= 0) return 0;

			journal.updateSnapshots(transaction);
			int remaining = virtual.getAmount() - drained;
			stagedTanks.put(index, remaining > 0 ? virtual.copyWithAmount(remaining) : FluidStack.EMPTY);
			pendingOps.add(new FluidOp(OpType.EXTRACT, index, resource.toStack(drained)));
			return drained;
		}
	}
}
