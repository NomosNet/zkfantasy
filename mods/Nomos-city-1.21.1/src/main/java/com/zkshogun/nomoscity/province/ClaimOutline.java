package com.zkshogun.nomoscity.province;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Outer and hole contours of a union of axis-aligned rectangles. */
public final class ClaimOutline {
	public record Rect(double minX, double minZ, double maxX, double maxZ) {
	}

	public record Loop(List<double[]> points) {
	}

	private record Iv(double a, double b) {
	}

	private record Pt(long x, long z) {
		private static Pt of(double x, double z) {
			return new Pt(Math.round(x * 1000.0), Math.round(z * 1000.0));
		}

		private double xd() {
			return this.x / 1000.0;
		}

		private double zd() {
			return this.z / 1000.0;
		}
	}

	private record Seg(Pt a, Pt b) {
		private Pt other(Pt point) {
			return point.equals(this.a) ? this.b : this.a;
		}
	}

	private ClaimOutline() {
	}

	public static List<Loop> loops(List<Rect> rects) {
		List<Seg> segments = new ArrayList<>();
		boundaries(rects, true, segments);
		boundaries(rects, false, segments);
		if (segments.isEmpty()) {
			return List.of();
		}
		Map<Pt, List<Integer>> at = new HashMap<>();
		for (int i = 0; i < segments.size(); i++) {
			at.computeIfAbsent(segments.get(i).a, key -> new ArrayList<>()).add(i);
			at.computeIfAbsent(segments.get(i).b, key -> new ArrayList<>()).add(i);
		}
		boolean[] used = new boolean[segments.size()];
		List<Loop> loops = new ArrayList<>();
		for (int i = 0; i < segments.size(); i++) {
			if (used[i]) {
				continue;
			}
			used[i] = true;
			List<Pt> points = new ArrayList<>();
			Pt start = segments.get(i).a;
			Pt current = segments.get(i).b;
			points.add(start);
			points.add(current);
			int guard = 0;
			while (!current.equals(start) && guard++ <= segments.size()) {
				int next = unused(at.get(current), used);
				if (next < 0) {
					break;
				}
				used[next] = true;
				current = segments.get(next).other(current);
				points.add(current);
			}
			if (!current.equals(start) || points.size() < 4) {
				continue;
			}
			if (points.get(points.size() - 1).equals(start)) {
				points.remove(points.size() - 1);
			}
			if (points.size() < 3) {
				continue;
			}
			List<double[]> shape = new ArrayList<>(points.size());
			for (Pt point : points) {
				shape.add(new double[] {point.xd(), point.zd()});
			}
			loops.add(new Loop(shape));
		}
		return loops;
	}

	private static void boundaries(List<Rect> rects, boolean vertical, List<Seg> out) {
		TreeSet<Double> axes = new TreeSet<>();
		for (Rect rect : rects) {
			axes.add(vertical ? rect.minX : rect.minZ);
			axes.add(vertical ? rect.maxX : rect.maxZ);
		}
		for (double axis : axes) {
			List<Iv> behind = new ArrayList<>();
			List<Iv> ahead = new ArrayList<>();
			for (Rect rect : rects) {
				boolean coversBehind = vertical ? rect.minX < axis && rect.maxX >= axis : rect.minZ < axis && rect.maxZ >= axis;
				boolean coversAhead = vertical ? rect.minX <= axis && rect.maxX > axis : rect.minZ <= axis && rect.maxZ > axis;
				if (coversBehind) {
					behind.add(vertical ? new Iv(rect.minZ, rect.maxZ) : new Iv(rect.minX, rect.maxX));
				}
				if (coversAhead) {
					ahead.add(vertical ? new Iv(rect.minZ, rect.maxZ) : new Iv(rect.minX, rect.maxX));
				}
			}
			for (Iv span : xor(behind, ahead)) {
				Pt from = vertical ? Pt.of(axis, span.a) : Pt.of(span.a, axis);
				Pt to = vertical ? Pt.of(axis, span.b) : Pt.of(span.b, axis);
				if (!from.equals(to)) {
					out.add(new Seg(from, to));
				}
			}
		}
	}

	private static int unused(List<Integer> incident, boolean[] used) {
		if (incident == null) {
			return -1;
		}
		for (int index : incident) {
			if (!used[index]) {
				return index;
			}
		}
		return -1;
	}

	private static List<Iv> xor(List<Iv> left, List<Iv> right) {
		List<Iv> a = merge(left);
		List<Iv> b = merge(right);
		TreeSet<Double> coords = new TreeSet<>();
		for (Iv span : a) {
			coords.add(span.a);
			coords.add(span.b);
		}
		for (Iv span : b) {
			coords.add(span.a);
			coords.add(span.b);
		}
		Double[] marks = coords.toArray(new Double[0]);
		List<Iv> result = new ArrayList<>();
		Iv current = null;
		for (int i = 0; i + 1 < marks.length; i++) {
			double mid = (marks[i] + marks[i + 1]) * 0.5;
			if (contains(a, mid) == contains(b, mid)) {
				current = null;
				continue;
			}
			if (current != null && Math.abs(current.b - marks[i]) < 1.0e-6) {
				current = new Iv(current.a, marks[i + 1]);
				result.set(result.size() - 1, current);
			} else {
				current = new Iv(marks[i], marks[i + 1]);
				result.add(current);
			}
		}
		return result;
	}

	private static boolean contains(List<Iv> spans, double value) {
		for (Iv span : spans) {
			if (span.a <= value && value <= span.b) {
				return true;
			}
		}
		return false;
	}

	private static List<Iv> merge(List<Iv> raw) {
		List<Iv> sorted = new ArrayList<>();
		for (Iv span : raw) {
			if (span.b - span.a > 1.0e-6) {
				sorted.add(span.a <= span.b ? span : new Iv(span.b, span.a));
			}
		}
		sorted.sort(Comparator.comparingDouble(span -> span.a));
		List<Iv> merged = new ArrayList<>();
		for (Iv span : sorted) {
			if (merged.isEmpty() || span.a > merged.get(merged.size() - 1).b + 1.0e-6) {
				merged.add(span);
			} else {
				Iv last = merged.get(merged.size() - 1);
				merged.set(merged.size() - 1, new Iv(last.a, Math.max(last.b, span.b)));
			}
		}
		return merged;
	}
}
