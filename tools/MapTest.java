import com.aot.build.gen.MapPlan;
import com.aot.build.gen.Sink;

import java.io.*;
import java.util.*;

/** 마크 없이 맵 생성기를 돌려 블럭 배열을 덤프 (미리보기 렌더러용). */
public class MapTest {
	static int F, N, Y0 = -5, Y1 = 90, NY = Y1 - Y0 + 1;
	static short[] grid;
	static List<String> pal = new ArrayList<>();
	static Map<String, Short> idx = new HashMap<>();

	public static void main(String[] a) throws Exception {
		int R = a.length > 0 ? Integer.parseInt(a[0]) : 110;
		MapPlan plan = new MapPlan(R);
		F = plan.F + 2;
		N = 2 * F + 1;
		grid = new short[N * N * NY];
		pal.add("air");
		idx.put("air", (short) 0);
		Set<String> bad = new TreeSet<>();
		Sink s = new Sink() {
			public void set(int x, int y, int z, String st) {
				if (Math.abs(x) > F || Math.abs(z) > F || y < Y0 || y > Y1) return;
				if (!st.matches("[a-z_:]+(\\[[a-z_]+=[a-z0-9_]+(,[a-z_]+=[a-z0-9_]+)*\\])?")) bad.add(st);
				Short i = idx.get(st);
				if (i == null) {
					i = (short) pal.size();
					pal.add(st);
					idx.put(st, i);
				}
				grid[((x + F) * N + (z + F)) * NY + (y - Y0)] = i;
			}

			public String get(int x, int y, int z) {
				if (Math.abs(x) > F || Math.abs(z) > F || y < Y0 || y > Y1) return "air";
				String st = pal.get(grid[((x + F) * N + (z + F)) * NY + (y - Y0)]);
				int b = st.indexOf('[');
				return b < 0 ? st : st.substring(0, b);
			}
		};
		long t = System.currentTimeMillis();
		List<Runnable> jobs = plan.jobs(s);
		for (Runnable r : jobs) r.run();
		System.out.println("jobs=" + jobs.size() + " ms=" + (System.currentTimeMillis() - t));
		System.out.println("bad=" + bad);
		long count = 0;
		for (short v : grid) if (v != 0) count++;
		System.out.println("nonair=" + count + " palette=" + pal.size());
		try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(a.length > 1 ? a[1] : "/tmp/map.bin")))) {
			o.writeInt(F);
			o.writeInt(Y0);
			o.writeInt(Y1);
			o.writeInt(pal.size());
			for (String p : pal) o.writeUTF(p);
			for (short v : grid) o.writeShort(v);
		}
	}
}
