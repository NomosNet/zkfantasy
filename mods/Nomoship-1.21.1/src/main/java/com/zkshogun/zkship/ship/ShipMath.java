package com.zkshogun.zkship.ship;

import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ShipMath {
	private ShipMath() {
	}

	public static Vec3 rotate(Vec3 vector, float yawDegrees) {
		double rad = Math.toRadians(yawDegrees);
		double cos = Math.cos(rad);
		double sin = Math.sin(rad);
		double x = vector.x * cos - vector.z * sin;
		double z = vector.x * sin + vector.z * cos;
		return new Vec3(x, vector.y, z);
	}

	public static Vec3 inverse(Vec3 vector, float yawDegrees) {
		return rotate(vector, -yawDegrees);
	}

	public static float snapYaw(float yaw) {
		return yawQuarters(yaw) * 90.0F;
	}

	public static int yawQuarters(float yawDegrees) {
		return Math.floorMod(Math.round(yawDegrees / 90.0F), 4);
	}

	public static BlockPos rotateBlock(BlockPos pos, int quarters) {
		int turns = Math.floorMod(quarters, 4);
		int x = pos.getX();
		int z = pos.getZ();
		return switch (turns) {
			case 1 -> new BlockPos(-z, pos.getY(), x);
			case 2 -> new BlockPos(-x, pos.getY(), -z);
			case 3 -> new BlockPos(z, pos.getY(), -x);
			default -> pos.immutable();
		};
	}

	public static BlockState rotateState(BlockState state, int quarters) {
		int turns = Math.floorMod(quarters, 4);
		if (turns == 0) {
			return state;
		}
		BlockState result = state;
		result = rotateDirectionProperties(result, turns);
		result = rotateAxes(result, turns);
		result = rotateSpin(result, turns);
		result = rotateSides(result, turns);
		result = rotateRails(result, turns);
		return result;
	}

	public static boolean rotationFaithful(BlockState state) {
		boolean sides = hasAllSides(state);
		for (Property<?> property : state.getProperties()) {
			Class<?> type = property.getValueClass();
			if (type == Direction.class || type == Direction.Axis.class || type == RailShape.class) {
				continue;
			}
			if (type == Integer.class && property.getName().equals("rotation")) {
				continue;
			}
			String name = property.getName();
			if (name.equals("north") || name.equals("east") || name.equals("south") || name.equals("west")) {
				if (!sides) {
					return false;
				}
				continue;
			}
			if (type == FrontAndTop.class) {
				return false;
			}
		}
		return true;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState rotateDirectionProperties(BlockState state, int turns) {
		BlockState result = state;
		for (Property property : state.getProperties()) {
			if (property.getValueClass() != Direction.class) {
				continue;
			}
			Direction value = (Direction) state.getValue(property);
			if (!value.getAxis().isHorizontal()) {
				continue;
			}
			result = result.setValue(property, rotateDirection(value, turns));
		}
		return result;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState rotateAxes(BlockState state, int turns) {
		if ((turns & 1) == 0) {
			return state;
		}
		BlockState result = state;
		for (Property property : state.getProperties()) {
			if (property.getValueClass() != Direction.Axis.class) {
				continue;
			}
			Direction.Axis axis = (Direction.Axis) state.getValue(property);
			if (axis == Direction.Axis.X) {
				result = result.setValue(property, Direction.Axis.Z);
			} else if (axis == Direction.Axis.Z) {
				result = result.setValue(property, Direction.Axis.X);
			}
		}
		return result;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState rotateSpin(BlockState state, int turns) {
		BlockState result = state;
		for (Property property : state.getProperties()) {
			if (property.getValueClass() != Integer.class || !property.getName().equals("rotation")) {
				continue;
			}
			int rotation = (Integer) state.getValue(property);
			result = result.setValue(property, (rotation + turns * 4) & 15);
		}
		return result;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState rotateSides(BlockState state, int turns) {
		Property north = propertyNamed(state, "north");
		Property east = propertyNamed(state, "east");
		Property south = propertyNamed(state, "south");
		Property west = propertyNamed(state, "west");
		if (north == null || east == null || south == null || west == null) {
			return state;
		}
		if (north.getValueClass() != east.getValueClass()
				|| north.getValueClass() != south.getValueClass()
				|| north.getValueClass() != west.getValueClass()) {
			return state;
		}
		Property[] props = {north, east, south, west};
		Object[] values = new Object[4];
		for (int i = 0; i < 4; i++) {
			values[i] = state.getValue(props[i]);
		}
		BlockState result = state;
		for (int i = 0; i < 4; i++) {
			result = result.setValue(props[i], (Comparable) values[Math.floorMod(i - turns, 4)]);
		}
		return result;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState rotateRails(BlockState state, int turns) {
		BlockState result = state;
		for (Property property : state.getProperties()) {
			if (property.getValueClass() != RailShape.class) {
				continue;
			}
			RailShape shape = (RailShape) state.getValue(property);
			result = result.setValue(property, rotateRail(shape, turns));
		}
		return result;
	}

	private static RailShape rotateRail(RailShape shape, int turns) {
		RailShape result = shape;
		for (int i = 0; i < Math.floorMod(turns, 4); i++) {
			result = switch (result) {
				case NORTH_SOUTH -> RailShape.EAST_WEST;
				case EAST_WEST -> RailShape.NORTH_SOUTH;
				case ASCENDING_EAST -> RailShape.ASCENDING_SOUTH;
				case ASCENDING_SOUTH -> RailShape.ASCENDING_WEST;
				case ASCENDING_WEST -> RailShape.ASCENDING_NORTH;
				case ASCENDING_NORTH -> RailShape.ASCENDING_EAST;
				case SOUTH_EAST -> RailShape.SOUTH_WEST;
				case SOUTH_WEST -> RailShape.NORTH_WEST;
				case NORTH_WEST -> RailShape.NORTH_EAST;
				case NORTH_EAST -> RailShape.SOUTH_EAST;
			};
		}
		return result;
	}

	private static boolean hasAllSides(BlockState state) {
		return propertyNamed(state, "north") != null
				&& propertyNamed(state, "east") != null
				&& propertyNamed(state, "south") != null
				&& propertyNamed(state, "west") != null;
	}

	private static Property<?> propertyNamed(BlockState state, String name) {
		Collection<Property<?>> properties = state.getProperties();
		for (Property<?> property : properties) {
			if (property.getName().equals(name)) {
				return property;
			}
		}
		return null;
	}

	private static Direction rotateDirection(Direction direction, int quarters) {
		Direction result = direction;
		for (int i = 0; i < Math.floorMod(quarters, 4); i++) {
			result = result.getClockWise();
		}
		return result;
	}

	public static Matrix4f rotationMatrix(float yawDegrees) {
		float rad = yawDegrees * Mth.DEG_TO_RAD;
		float cos = Mth.cos(rad);
		float sin = Mth.sin(rad);
		// Column transform matches rotate(): local +Z at 90° goes to world -X.
		return new Matrix4f(
				cos, 0.0F, sin, 0.0F,
				0.0F, 1.0F, 0.0F, 0.0F,
				-sin, 0.0F, cos, 0.0F,
				0.0F, 0.0F, 0.0F, 1.0F);
	}
}
