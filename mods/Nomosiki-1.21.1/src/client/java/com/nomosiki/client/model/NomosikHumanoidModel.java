package com.nomosiki.client.model;

import com.nomosiki.compat.melodies.NomosikImmersiveMelodiesCompat;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/**
 * Vanilla {@link PlayerModel} for nomosiki units.
 * <ul>
 *   <li>Sets {@link ArmPose} like {@code PlayerRenderer} — mobs otherwise never get {@link ArmPose#BLOCK}.</li>
 *   <li>{@link NomosikMountedPoses} — bow draw (vanilla is incomplete on PlayerModel mobs / riding).</li>
 *   <li>{@link #setupAttackAnimation} — re-run after {@code riding} arm pose with {@code riding=false} for melee.</li>
 * </ul>
 */
public class NomosikHumanoidModel<T extends LivingEntity> extends PlayerModel<T> {
	public NomosikHumanoidModel(ModelPart root, boolean slim) {
		super(root, slim);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.prepareArmPoses(entity);
		super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

		if (entity instanceof com.nomosiki.entity.MageEntity mage) {
			float charge = mage.chargeAge(ageInTicks), release = mage.releaseAge(ageInTicks);
			if (charge < 200 || release < 9) {
				boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
				var wand = right ? rightArm : leftArm;
				var palm = right ? leftArm : rightArm;
				float sign = right ? 1 : -1;
				float weight = release < 9 ? Math.min(1, (9-release)/6) : Math.min(1, charge/5);
				float cast = release < 9 ? Math.min(1, release/2) : 0;
				float sway = (float)Math.sin(ageInTicks*.55)*.09f;
				wand.xRot += weight*(-2.45f + cast*.97f + head.xRot + sway - wand.xRot);
				wand.yRot += weight*(head.yRot + sign*(.36f-cast*.46f) - wand.yRot);
				wand.zRot = sign*weight*(.27f+sway)*(1-cast);
				palm.xRot += weight*(-1.32f + head.xRot - sway + cast*.66f - palm.xRot);
				palm.yRot += weight*(head.yRot + sign*.33f - palm.yRot);
				palm.zRot = -sign*weight*.16f;
				rightSleeve.copyFrom(rightArm);
				leftSleeve.copyFrom(leftArm);
				return;
			}
		}

		if (NomosikImmersiveMelodiesCompat.isHoldingInstrument(entity)) {
			return;
		}

		if (entity.isUsingItem()) {
			UseAnim useAnim = entity.getUseItem().getUseAnimation();
			if (useAnim == UseAnim.BOW) {
				NomosikMountedPoses.applyBow(this, entity, entity.getUseItem());
				com.nomosiki.client.compat.emote.NomosikEmoteApplier.apply(this, entity, ageInTicks);
				return;
			}
			if (useAnim == UseAnim.BLOCK || useAnim == UseAnim.CROSSBOW) {
				// ArmPose.BLOCK / CROSSBOW_CHARGE already applied in super; do not overwrite with melee swing.
				com.nomosiki.client.compat.emote.NomosikEmoteApplier.apply(this, entity, ageInTicks);
				return;
			}
		}

		// attackTime is set by LivingEntityRenderer from entity.getAttackAnim(); reapply swing after riding pose.
		if (this.attackTime > 0.0F) {
			boolean wasRiding = this.riding;
			this.riding = false;
			this.setupAttackAnimation(entity, ageInTicks);
			this.riding = wasRiding;
		}

		com.nomosiki.client.compat.emote.NomosikEmoteApplier.apply(this, entity, ageInTicks);
	}

	/**
	 * Mirror {@code PlayerRenderer#setModelProperties} arm poses.
	 * Shared wide/slim model instances must be reset every frame or BLOCK leaks between entities.
	 */
	private void prepareArmPoses(T entity) {
		boolean rightHanded = entity.getMainArm() == HumanoidArm.RIGHT;
		ItemStack mainHand = entity.getMainHandItem();
		ItemStack offHand = entity.getOffhandItem();

		HumanoidModel.ArmPose mainPose = mainHand.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
		HumanoidModel.ArmPose offPose = offHand.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;

		if (entity.isUsingItem() && entity.getUseItemRemainingTicks() > 0) {
			UseAnim useAnim = entity.getUseItem().getUseAnimation();
			if (useAnim == UseAnim.BLOCK) {
				if (entity.getUsedItemHand() == InteractionHand.MAIN_HAND) {
					mainPose = ArmPose.BLOCK;
				} else {
					offPose = ArmPose.BLOCK;
				}
			} else if (useAnim == UseAnim.CROSSBOW) {
				if (entity.getUsedItemHand() == InteractionHand.MAIN_HAND) {
					mainPose = ArmPose.CROSSBOW_CHARGE;
				} else {
					offPose = ArmPose.CROSSBOW_CHARGE;
				}
			}
		}

		if (rightHanded) {
			this.rightArmPose = mainPose;
			this.leftArmPose = offPose;
		} else {
			this.rightArmPose = offPose;
			this.leftArmPose = mainPose;
		}
	}
}
