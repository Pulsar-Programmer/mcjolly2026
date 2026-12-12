package net.christmasmc.christmas.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

record GrappleMesh(PoseStack.Pose pose, VertexConsumer vertices) {
	private static final double PITCH = .21;
	private static final int[] STEEL = {0xff9fcfed, 0xff435d84, 0xff20304a, 0xff638ab1};
	private static final int[] FROST = {0xffffffff, 0xff91faff, 0xff239fcf, 0xff4fdfff};
	private static final int[] BRASS = {0xffffefab, 0xffffbb47, 0xff844029, 0xffd97930};

	void draw(Vec3 start, Vec3 span, double pulse) {
		double length = span.length();
		if (length < .15) return;
		Vec3 axis = span.normalize();
		Vec3 side = axis.cross(Math.abs(axis.y) > .99 ? Vec3.X_AXIS : Vec3.Y_AXIS).normalize();
		Vec3 up = side.cross(axis);
		Vec3 tip = start.add(span);
		// Feed whole links out from the hook so the pitch stays fixed as the line shortens.
		for (int i = 0; ; i++) {
			double distance = .32 + i * PITCH;
			if (distance > length + .04) break;
			Vec3 center = tip.subtract(axis.scale(distance));
			Vec3 across = i % 2 == 0 ? side : up;
			boolean lit = pulse >= 0 && pulse <= 1 && Math.abs(distance / length - pulse) < .09;
			link(center, axis, across, lit ? FROST : STEEL);
		}

		Vec3 base = tip.subtract(axis.scale(.27));
		rod(base, tip, side, .045, FROST);
		rod(base, base.add(axis.scale(.08)), side, .068, BRASS);
		double spread = pulse < 0 ? .105 : .17;
		for (Vec3 arm : new Vec3[]{side, side.reverse(), up, up.reverse()}) {
			Vec3 elbow = tip.subtract(axis.scale(.12)).add(arm.scale(spread));
			Vec3 barb = elbow.subtract(axis.scale(.11)).subtract(arm.scale(.045));
			rod(tip, elbow, arm.cross(axis), .038, STEEL);
			rod(elbow, barb, arm.cross(axis), .032, FROST);
		}
	}

	// Sweep a diamond cross section around an octagon. The four shades give each
	// link a bright bevel and dark inner edge even against snow or in a cave.
	private void link(Vec3 center, Vec3 axis, Vec3 across, int[] colors) {
		Vec3 depth = axis.cross(across).scale(.024);
		Vec3[] previous = null;
		for (int i = 0; i <= 8; i++) {
			double angle = (i % 8) * Math.PI / 4;
			double x = Math.cos(angle), y = Math.sin(angle);
			Vec3 middle = center.add(axis.scale(.135 * x)).add(across.scale(.075 * y));
			Vec3 rim = axis.scale(.025 * x).add(across.scale(.025 * y));
			Vec3[] current = section(middle, rim, depth);
			if (previous != null) connect(previous, current, colors);
			previous = current;
		}
	}

	private void rod(Vec3 a, Vec3 b, Vec3 normal, double width, int[] colors) {
		Vec3 u = normal.scale(width);
		Vec3 v = b.subtract(a).normalize().cross(u);
		connect(section(a, u, v), section(b, u, v), colors);
	}

	private static Vec3[] section(Vec3 center, Vec3 u, Vec3 v) {
		return new Vec3[]{center.add(u), center.add(v), center.subtract(u), center.subtract(v)};
	}

	private void connect(Vec3[] a, Vec3[] b, int[] colors) {
		for (int i = 0; i < 4; i++) {
			int next = (i + 1) % 4;
			vertex(a[i], colors[i]);
			vertex(a[next], colors[i]);
			vertex(b[next], colors[i]);
			vertex(b[i], colors[i]);
		}
	}

	private void vertex(Vec3 point, int color) {
		vertices.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(color);
	}
}
