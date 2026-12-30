package com.simibubi.create.foundation.capability;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import com.simibubi.create.foundation.fluid.CombinedTankWrapper;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import com.simibubi.create.foundation.item.SmartInventory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

class CreateLegacyCapsTest {

	private static DataComponentType<SimpleFluidContent> TEST_FLUID_COMPONENT;

	@BeforeAll
	static void registerTestFluidItem() throws Exception {
		BuiltInRegistries.ITEM.listElements().forEach(holder -> {
			if (!holder.areComponentsBound()) {
				int maxStack = (holder.value() == Items.WATER_BUCKET || holder.value() == Items.LAVA_BUCKET) ? 1
					: (holder.value() == Items.BUCKET ? 16 : 64);
				holder.bindComponents(DataComponentMap.builder()
					.set(DataComponents.MAX_STACK_SIZE, maxStack)
					.build());
			}
		});
		BuiltInRegistries.FLUID.listElements().forEach(holder -> {
			if (!holder.areComponentsBound()) {
				holder.bindComponents(DataComponentMap.EMPTY);
			}
		});

		TEST_FLUID_COMPONENT = DataComponentType.<SimpleFluidContent>builder()
			.persistent(SimpleFluidContent.CODEC)
			.build();

		Constructor<RegisterCapabilitiesEvent> ctor = RegisterCapabilitiesEvent.class.getDeclaredConstructor();
		ctor.setAccessible(true);
		RegisterCapabilitiesEvent event = ctor.newInstance();
		event.registerItem(
			Capabilities.Fluid.ITEM,
			(stack, access) -> new ItemAccessFluidHandler(access, TEST_FLUID_COMPONENT, 1000),
			Items.BOWL
		);
	}

	@Test
	void waterBucketEmptyingSyncsContainerToEmptyBucket() {
		ItemStack waterBucket = new ItemStack(Items.WATER_BUCKET);
		IFluidHandlerItem handler = CreateLegacyCaps.getFluidHandlerItem(waterBucket);
		assertNotNull(handler);

		FluidStack simDrained = handler.drain(1000, FluidAction.SIMULATE);
		assertEquals(Fluids.WATER, simDrained.getFluid());
		assertEquals(1000, simDrained.getAmount());
		assertEquals(Items.WATER_BUCKET, handler.getContainer().getItem());

		FluidStack drained = handler.drain(1000, FluidAction.EXECUTE);
		assertEquals(Fluids.WATER, drained.getFluid());
		assertEquals(1000, drained.getAmount());
		assertEquals(Items.BUCKET, handler.getContainer().getItem());
		assertEquals(1, handler.getContainer().getCount());

		FluidStack secondDrain = handler.drain(1000, FluidAction.EXECUTE);
		assertTrue(secondDrain.isEmpty());
		assertEquals(Items.BUCKET, handler.getContainer().getItem());
	}

	@Test
	void emptyBucketFillingSyncsContainerToWaterBucket() {
		ItemStack emptyBucket = new ItemStack(Items.BUCKET);
		IFluidHandlerItem handler = CreateLegacyCaps.getFluidHandlerItem(emptyBucket);
		assertNotNull(handler);

		int simFilled = handler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.SIMULATE);
		assertEquals(1000, simFilled);
		assertEquals(Items.BUCKET, handler.getContainer().getItem());

		int filled = handler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
		assertEquals(1000, filled);
		assertEquals(Items.WATER_BUCKET, handler.getContainer().getItem());
		assertEquals(1, handler.getContainer().getCount());

		int secondFill = handler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
		assertEquals(0, secondFill);
		assertEquals(Items.WATER_BUCKET, handler.getContainer().getItem());
	}

	@Test
	void stackedEmptyBucketsCanSimulateFill() {
		ItemStack stackedBuckets = new ItemStack(Items.BUCKET, 16);
		IFluidHandlerItem handler = CreateLegacyCaps.getFluidHandlerItem(stackedBuckets);
		assertNotNull(handler);

		int simFilled = handler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.SIMULATE);
		assertEquals(1000, simFilled);
	}

	@Test
	void moddedFluidContainerPreservesDataComponentsOnPartialTransfer() {
		ItemStack container = new ItemStack(Items.BOWL);
		IFluidHandlerItem handler = CreateLegacyCaps.getFluidHandlerItem(container);
		assertNotNull(handler);

		assertEquals(350, handler.fill(new FluidStack(Fluids.WATER, 350), FluidAction.EXECUTE));
		SimpleFluidContent afterFirstFill = handler.getContainer().get(TEST_FLUID_COMPONENT);
		assertNotNull(afterFirstFill);
		assertEquals(Fluids.WATER, afterFirstFill.getFluid());
		assertEquals(350, afterFirstFill.getAmount());

		assertEquals(400, handler.fill(new FluidStack(Fluids.WATER, 400), FluidAction.EXECUTE));
		SimpleFluidContent afterSecondFill = handler.getContainer().get(TEST_FLUID_COMPONENT);
		assertNotNull(afterSecondFill);
		assertEquals(750, afterSecondFill.getAmount());

		FluidStack simDrain = handler.drain(250, FluidAction.SIMULATE);
		assertEquals(250, simDrain.getAmount());
		assertEquals(750, handler.getContainer().get(TEST_FLUID_COMPONENT).getAmount());

		FluidStack drained = handler.drain(250, FluidAction.EXECUTE);
		assertEquals(Fluids.WATER, drained.getFluid());
		assertEquals(250, drained.getAmount());
		assertEquals(500, handler.getContainer().get(TEST_FLUID_COMPONENT).getAmount());
	}

	private static SyncedBlockEntity testSyncedBlockEntity(AtomicInteger notifyUpdates) {
		return new SyncedBlockEntity(BlockEntityType.CHEST, BlockPos.ZERO, Blocks.CHEST.defaultBlockState()) {
			@Override
			public void notifyUpdate() {
				notifyUpdates.incrementAndGet();
			}
		};
	}

	@Test
	void smartInventoryForbidExtractionAbortedTransactionHasZeroSideEffects() {
		AtomicInteger callbacks = new AtomicInteger();
		AtomicInteger notifyUpdates = new AtomicInteger();
		SmartInventory inv = new SmartInventory(1, testSyncedBlockEntity(notifyUpdates))
			.forbidExtraction()
			.whenContentsChanged(slot -> callbacks.incrementAndGet());
		ResourceHandler<ItemResource> handler = CreateLegacyCaps.toItemResourceHandler(inv);
		ItemResource stone = ItemResource.of(Items.COBBLESTONE);

		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(16, handler.insert(0, stone, 16, tx));
			assertEquals(16, handler.getAmountAsInt(0));
			assertEquals(stone, handler.getResource(0));
			assertTrue(inv.getStackInSlot(0).isEmpty());
			assertEquals(0, callbacks.get());
			assertEquals(0, notifyUpdates.get());
		}

		assertTrue(inv.getStackInSlot(0).isEmpty());
		assertEquals(0, handler.getAmountAsInt(0));
		assertEquals(0, callbacks.get());
		assertEquals(0, notifyUpdates.get());

		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(16, handler.insert(0, stone, 16, tx));
			tx.commit();
		}

		assertEquals(16, inv.getStackInSlot(0).getCount());
		assertEquals(Items.COBBLESTONE, inv.getStackInSlot(0).getItem());
		assertEquals(1, callbacks.get());
		assertEquals(1, notifyUpdates.get());
	}

	@Test
	void smartInventoryForbidInsertionAbortedTransactionPreservesItems() {
		AtomicInteger callbacks = new AtomicInteger();
		AtomicInteger notifyUpdates = new AtomicInteger();
		SmartInventory inv = new SmartInventory(1, testSyncedBlockEntity(notifyUpdates))
			.forbidInsertion()
			.whenContentsChanged(slot -> callbacks.incrementAndGet());
		inv.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 32));
		callbacks.set(0);
		notifyUpdates.set(0);

		ResourceHandler<ItemResource> handler = CreateLegacyCaps.toItemResourceHandler(inv);
		ItemResource iron = ItemResource.of(Items.IRON_INGOT);

		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(12, handler.extract(0, iron, 12, tx));
			assertEquals(20, handler.getAmountAsInt(0));
			assertEquals(32, inv.getStackInSlot(0).getCount());
			assertEquals(0, callbacks.get());
			assertEquals(0, notifyUpdates.get());
		}

		assertEquals(32, inv.getStackInSlot(0).getCount());
		assertEquals(32, handler.getAmountAsInt(0));
		assertEquals(0, callbacks.get());
		assertEquals(0, notifyUpdates.get());

		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(12, handler.extract(0, iron, 12, tx));
			tx.commit();
		}

		assertEquals(20, inv.getStackInSlot(0).getCount());
		assertEquals(1, callbacks.get());
		assertEquals(1, notifyUpdates.get());
	}

	@Test
	void nestedItemTransactionsHandleInnerAbortAndOuterAbort() {
		ItemStackHandler inv = new ItemStackHandler(1);
		ResourceHandler<ItemResource> handler = CreateLegacyCaps.toItemResourceHandler(inv);
		ItemResource stone = ItemResource.of(Items.COBBLESTONE);

		try (Transaction outer = Transaction.openRoot()) {
			assertEquals(10, handler.insert(0, stone, 10, outer));
			try (Transaction inner = Transaction.open(outer)) {
				assertEquals(5, handler.insert(0, stone, 5, inner));
				assertEquals(15, handler.getAmountAsInt(0));
			}
			assertEquals(10, handler.getAmountAsInt(0));
			outer.commit();
		}
		assertEquals(10, inv.getStackInSlot(0).getCount());

		try (Transaction outer = Transaction.openRoot()) {
			try (Transaction inner = Transaction.open(outer)) {
				assertEquals(5, handler.insert(0, stone, 5, inner));
				inner.commit();
			}
			assertEquals(15, handler.getAmountAsInt(0));
		}
		assertEquals(10, inv.getStackInSlot(0).getCount());
	}

	@Test
	void basinStyleCombinedTankRespectsSlotIndexVarietyAndRollback() {
		AtomicInteger callbacks = new AtomicInteger();
		SmartFluidTank out0 = new SmartFluidTank(1000, f -> callbacks.incrementAndGet());
		SmartFluidTank out1 = new SmartFluidTank(1000, f -> callbacks.incrementAndGet());
		SmartFluidTank in0 = new SmartFluidTank(1000, f -> callbacks.incrementAndGet());
		SmartFluidTank in1 = new SmartFluidTank(1000, f -> callbacks.incrementAndGet());

		CombinedTankWrapper outputTank = new CombinedTankWrapper(out0, out1) {
			@Override
			public int fill(FluidStack resource, FluidAction action) {
				return 0;
			}

			@Override
			public boolean canInsertTank(int tank) {
				return false;
			}

			@Override
			public int fillTank(int tank, FluidStack resource, FluidAction action) {
				return 0;
			}
		}.enforceVariety();

		CombinedTankWrapper inputTank = new CombinedTankWrapper(in0, in1).enforceVariety();
		CombinedTankWrapper basinFluidCap = new CombinedTankWrapper(outputTank, inputTank);

		ResourceHandler<FluidResource> handler = CreateLegacyCaps.toFluidResourceHandler(basinFluidCap);
		FluidResource water = FluidResource.of(Fluids.WATER);
		FluidResource lava = FluidResource.of(Fluids.LAVA);

		// Output tanks (0 and 1) forbid insertion and must NOT leak into input tanks (2 and 3)
		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(0, handler.insert(0, water, 500, tx));
			assertEquals(0, handler.insert(1, water, 500, tx));
			tx.commit();
		}
		assertTrue(out0.isEmpty());
		assertTrue(out1.isEmpty());
		assertTrue(in0.isEmpty());
		assertTrue(in1.isEmpty());
		assertEquals(0, callbacks.get());

		// Insert into specific index 3 (in1) must only fill in1, not in0
		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(500, handler.insert(3, water, 500, tx));
			// Same fluid into sibling tank 2 must be blocked by enforceVariety even before commit
			assertEquals(0, handler.insert(2, water, 200, tx));
			tx.commit();
		}
		assertTrue(in0.isEmpty());
		assertEquals(500, in1.getFluidAmount());
		assertEquals(Fluids.WATER, in1.getFluid().getFluid());

		// Aborted insert into index 2 must leave tank untouched with zero callbacks
		int callbacksBeforeAbort = callbacks.get();
		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(400, handler.insert(2, lava, 400, tx));
			assertEquals(400, handler.getAmountAsInt(2));
			assertTrue(in0.isEmpty());
		}
		assertTrue(in0.isEmpty());
		assertEquals(callbacksBeforeAbort, callbacks.get());

		// Populate output tank 0 directly with water so both tank 0 and tank 3 hold water
		out0.setFluid(new FluidStack(Fluids.WATER, 1000));
		callbacks.set(0);

		// Extract from index 3 must only drain in1, leaving out0 untouched
		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(300, handler.extract(3, water, 300, tx));
			tx.commit();
		}
		assertEquals(1000, out0.getFluidAmount());
		assertEquals(200, in1.getFluidAmount());

		// Aborted extract from output tank 0 (forbidInsertion) must NOT lose fluid or fire callbacks
		callbacks.set(0);
		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(400, handler.extract(0, water, 400, tx));
			assertEquals(600, handler.getAmountAsInt(0));
			assertEquals(1000, out0.getFluidAmount());
			assertEquals(0, callbacks.get());
		}
		assertEquals(1000, out0.getFluidAmount());
		assertEquals(0, callbacks.get());

		// Committed extract from index 0 drains only out0
		try (Transaction tx = Transaction.openRoot()) {
			assertEquals(400, handler.extract(0, water, 400, tx));
			tx.commit();
		}
		assertEquals(600, out0.getFluidAmount());
		assertEquals(200, in1.getFluidAmount());
	}

	@Test
	void nestedTransactionInLegacyWrappersDoesNotThrowAndUnwrapsRedundantLayers() {
		ItemStacksResourceHandler nativeItems = new ItemStacksResourceHandler(1);
		IItemHandler wrappedItems = CreateLegacyCaps.wrap(nativeItems);

		// Bidirectional unwrapping eliminates redundant layers (BeltTunnelBlockEntity proxy pattern)
		assertSame(nativeItems, CreateLegacyCaps.toItemResourceHandler(wrappedItems));
		IItemHandler legacyItems = new ItemStackHandler(1);
		assertSame(legacyItems, CreateLegacyCaps.wrap(CreateLegacyCaps.toItemResourceHandler(legacyItems)));

		FluidStacksResourceHandler nativeFluids = new FluidStacksResourceHandler(1, 1000);
		IFluidHandler wrappedFluids = CreateLegacyCaps.wrapFluid(nativeFluids);
		assertSame(nativeFluids, CreateLegacyCaps.toFluidResourceHandler(wrappedFluids));
		IFluidHandler legacyFluids = new SmartFluidTank(1000, f -> {});
		assertSame(legacyFluids, CreateLegacyCaps.wrapFluid(CreateLegacyCaps.toFluidResourceHandler(legacyFluids)));

		// Calling wrapped item/fluid handlers inside an active root transaction must open nested transactions
		try (Transaction outer = Transaction.openRoot()) {
			assertDoesNotThrow(() -> {
				ItemStack rem = wrappedItems.insertItem(0, new ItemStack(Items.DIAMOND, 4), false);
				assertTrue(rem.isEmpty());
				assertEquals(4, wrappedItems.getStackInSlot(0).getCount());

				int filled = wrappedFluids.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);
				assertEquals(500, filled);
				assertEquals(500, wrappedFluids.getFluidInTank(0).getAmount());
			});
			// Abort outer transaction -> nested changes must roll back
		}
		assertEquals(0, nativeItems.getAmountAsInt(0));
		assertEquals(0, nativeFluids.getAmountAsInt(0));

		// Commit outer transaction -> nested changes must persist
		try (Transaction outer = Transaction.openRoot()) {
			assertTrue(wrappedItems.insertItem(0, new ItemStack(Items.DIAMOND, 4), false).isEmpty());
			assertEquals(2, wrappedItems.extractItem(0, 2, false).getCount());
			assertEquals(500, wrappedFluids.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE));
			assertEquals(200, wrappedFluids.drain(200, FluidAction.EXECUTE).getAmount());
			outer.commit();
		}
		assertEquals(2, nativeItems.getAmountAsInt(0));
		assertEquals(300, nativeFluids.getAmountAsInt(0));
	}
}
