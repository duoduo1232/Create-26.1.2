package com.simibubi.create.foundation.fluid;

import java.util.function.IntFunction;

import net.createmod.catnip.api.data.Iterate;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.EmptyFluidHandler;

/**
 * Combines multiple IFluidHandlers into one interface (See CombinedInvWrapper
 * for items)
 */
public class CombinedTankWrapper implements IFluidHandler {

	protected final IFluidHandler[] itemHandler;
	protected final int[] baseIndex;
	protected final int tankCount;
	protected boolean enforceVariety;

	public CombinedTankWrapper(IFluidHandler... fluidHandlers) {
		this.itemHandler = fluidHandlers;
		this.baseIndex = new int[fluidHandlers.length];
		int index = 0;
		for (int i = 0; i < fluidHandlers.length; i++) {
			index += fluidHandlers[i].getTanks();
			baseIndex[i] = index;
		}
		this.tankCount = index;
	}

	public CombinedTankWrapper enforceVariety() {
		enforceVariety = true;
		return this;
	}

	@Override
	public int getTanks() {
		return tankCount;
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		int index = getIndexForSlot(tank);
		IFluidHandler handler = getHandlerFromIndex(index);
		tank = getSlotFromIndex(tank, index);
		return handler.getFluidInTank(tank);
	}

	@Override
	public int getTankCapacity(int tank) {
		int index = getIndexForSlot(tank);
		IFluidHandler handler = getHandlerFromIndex(index);
		int localSlot = getSlotFromIndex(tank, index);
		return handler.getTankCapacity(localSlot);
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		int index = getIndexForSlot(tank);
		IFluidHandler handler = getHandlerFromIndex(index);
		int localSlot = getSlotFromIndex(tank, index);
		return handler.isFluidValid(localSlot, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		if (resource.isEmpty())
			return 0;

		int filled = 0;
		resource = resource.copy();

		boolean fittingHandlerFound = false;
		Outer: for (boolean searchPass : Iterate.trueAndFalse) {
			for (IFluidHandler iFluidHandler : itemHandler) {

				for (int i = 0; i < iFluidHandler.getTanks(); i++)
					if (searchPass && FluidStack.isSameFluidSameComponents(iFluidHandler.getFluidInTank(i), resource))
						fittingHandlerFound = true;

				if (searchPass && !fittingHandlerFound)
					continue;

				int filledIntoCurrent = iFluidHandler.fill(resource, action);
				resource.shrink(filledIntoCurrent);
				filled += filledIntoCurrent;

				if (resource.isEmpty())
					break Outer;
				if (fittingHandlerFound && (enforceVariety || filledIntoCurrent != 0))
					break Outer;
			}
		}

		return filled;
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty())
			return resource;

		FluidStack drained = FluidStack.EMPTY;
		resource = resource.copy();

		for (IFluidHandler iFluidHandler : itemHandler) {
			FluidStack drainedFromCurrent = iFluidHandler.drain(resource, action);
			int amount = drainedFromCurrent.getAmount();
			resource.shrink(amount);

			if (!drainedFromCurrent.isEmpty() && (drained.isEmpty() || FluidStack.isSameFluidSameComponents(drainedFromCurrent, drained)))
				drained = new FluidStack(drainedFromCurrent.typeHolder(), amount + drained.getAmount(),
					drainedFromCurrent.getComponentsPatch());
			if (resource.isEmpty())
				break;
		}

		return drained;
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		FluidStack drained = FluidStack.EMPTY;

		for (IFluidHandler iFluidHandler : itemHandler) {
			FluidStack drainedFromCurrent = iFluidHandler.drain(maxDrain, action);
			int amount = drainedFromCurrent.getAmount();
			maxDrain -= amount;

			if (!drainedFromCurrent.isEmpty() && (drained.isEmpty() || FluidStack.isSameFluidSameComponents(drainedFromCurrent, drained)))
				drained = new FluidStack(drainedFromCurrent.typeHolder(), amount + drained.getAmount(),
					drainedFromCurrent.getComponentsPatch());
			if (maxDrain == 0)
				break;
		}

		return drained;
	}

	public boolean canInsertTank(int tank) {
		int index = getIndexForSlot(tank);
		IFluidHandler handler = getHandlerFromIndex(index);
		if (handler == EmptyFluidHandler.INSTANCE)
			return false;
		if (handler instanceof CombinedTankWrapper nested)
			return nested.canInsertTank(getSlotFromIndex(tank, index));
		return true;
	}

	public boolean canExtractTank(int tank) {
		int index = getIndexForSlot(tank);
		IFluidHandler handler = getHandlerFromIndex(index);
		if (handler == EmptyFluidHandler.INSTANCE)
			return false;
		if (handler instanceof CombinedTankWrapper nested)
			return nested.canExtractTank(getSlotFromIndex(tank, index));
		return true;
	}

	public boolean isVarietyBlocked(int tank, FluidStack resource, IntFunction<FluidStack> fluidLookup) {
		return isVarietyBlocked(tank, resource, 0, fluidLookup);
	}

	private boolean isVarietyBlocked(int localTank, FluidStack resource, int globalOffset,
		IntFunction<FluidStack> fluidLookup) {
		if (enforceVariety) {
			for (int i = 0; i < tankCount; i++) {
				if (i == localTank)
					continue;
				FluidStack other = fluidLookup.apply(globalOffset + i);
				if (!other.isEmpty() && FluidStack.isSameFluidSameComponents(other, resource))
					return true;
			}
		}
		int childIdx = getIndexForSlot(localTank);
		IFluidHandler child = getHandlerFromIndex(childIdx);
		if (child instanceof CombinedTankWrapper nested) {
			int childOffset = globalOffset + (childIdx > 0 ? baseIndex[childIdx - 1] : 0);
			return nested.isVarietyBlocked(getSlotFromIndex(localTank, childIdx), resource, childOffset, fluidLookup);
		}
		return false;
	}

	public int fillTank(int tank, FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || tank < 0 || tank >= tankCount)
			return 0;
		if (enforceVariety) {
			for (int i = 0; i < tankCount; i++) {
				if (i != tank && FluidStack.isSameFluidSameComponents(getFluidInTank(i), resource))
					return 0;
			}
		}
		int index = getIndexForSlot(tank);
		IFluidHandler handler = getHandlerFromIndex(index);
		if (handler == EmptyFluidHandler.INSTANCE)
			return 0;
		int localSlot = getSlotFromIndex(tank, index);
		if (handler instanceof CombinedTankWrapper nested)
			return nested.fillTank(localSlot, resource, action);
		return handler.fill(resource, action);
	}

	public FluidStack drainTank(int tank, FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || tank < 0 || tank >= tankCount)
			return FluidStack.EMPTY;
		int index = getIndexForSlot(tank);
		IFluidHandler handler = getHandlerFromIndex(index);
		if (handler == EmptyFluidHandler.INSTANCE)
			return FluidStack.EMPTY;
		int localSlot = getSlotFromIndex(tank, index);
		if (handler instanceof CombinedTankWrapper nested)
			return nested.drainTank(localSlot, resource, action);
		return handler.drain(resource, action);
	}

	protected int getIndexForSlot(int slot) {
		if (slot < 0)
			return -1;
		for (int i = 0; i < baseIndex.length; i++)
			if (slot - baseIndex[i] < 0)
				return i;
		return -1;
	}

	protected IFluidHandler getHandlerFromIndex(int index) {
		if (index < 0 || index >= itemHandler.length)
			return EmptyFluidHandler.INSTANCE;
		return itemHandler[index];
	}

	protected int getSlotFromIndex(int slot, int index) {
		if (index <= 0 || index >= baseIndex.length)
			return slot;
		return slot - baseIndex[index - 1];
	}
}
