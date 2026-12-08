import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * MapTest 덤프를 실제 블럭 텍스처로 아이소메트릭 렌더링.
 * 사용: java IsoRender map.bin blocks.txt texdir out.png k x0 z0 x1 z1 [yaw]
 * 카메라는 남동쪽(+x,+z)에서 북서쪽을 바라봄. yaw=1이면 남서쪽에서 (x 뒤집기).
 */
public class IsoRender {
	static int F, Y0, Y1, NY, N;
	static short[] g;
	static String[] pal;
	static int[] kind; // 0 air,1 full,2 slabB,3 slabT,4 post,5 cross,6 carpet,7 water,8 glass
	static BufferedImage[] topT, sideT;
	static int[] tint;
	static boolean flip;

	public static void main(String[] a) throws Exception {
		DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(a[0])));
		F = in.readInt();
		Y0 = in.readInt();
		Y1 = in.readInt();
		NY = Y1 - Y0 + 1;
		N = 2 * F + 1;
		int n = in.readInt();
		pal = new String[n];
		for (int i = 0; i < n; i++) pal[i] = in.readUTF();
		g = new short[N * N * NY];
		for (int i = 0; i < g.length; i++) g[i] = in.readShort();
		Map<String, String[]> bt = new HashMap<>();
		for (String l : Files.readAllLines(Path.of(a[1]))) {
			String[] p = l.split(" ");
			bt.put(p[0], p);
		}
		String texDir = a[2];
		int k = Integer.parseInt(a[4]);
		int x0 = Integer.parseInt(a[5]), z0 = Integer.parseInt(a[6]), x1 = Integer.parseInt(a[7]), z1 = Integer.parseInt(a[8]);
		flip = a.length > 9 && a[9].equals("1");
		kind = new int[n];
		topT = new BufferedImage[n];
		sideT = new BufferedImage[n];
		tint = new int[n];
		Map<String, BufferedImage> cache = new HashMap<>();
		for (int i = 1; i < n; i++) {
			String st = pal[i];
			String id = st.contains("[") ? st.substring(0, st.indexOf('[')) : st;
			kind[i] = kindOf(id, st);
			String[] p = bt.get(id);
			if (p == null) {
				System.out.println("no tex " + id);
				continue;
			}
			topT[i] = load(cache, texDir + "/" + p[1] + ".png");
			sideT[i] = load(cache, texDir + "/" + p[2] + ".png");
			tint[i] = p[3].equals("-") ? -1 : Integer.parseInt(p[3], 16);
		}
		// 화면 범위
		int W = (x1 - x0 + z1 - z0 + 2) * k;
		int H = (x1 - x0 + z1 - z0 + 2) * k / 2 + (NY + 2) * k;
		BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
		int sky = 0x9FC6F0;
		for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) img.setRGB(x, y, sky);
		int ou = -((x1 - x0) * 0 - (z1 - z0)) * k + k; // u 오프셋
		int ov = (NY + 1) * k;
		// x,z 를 화면 좌표계로 (flip 시 x 반전)
		int ax0 = x0, ax1 = x1;
		for (int s = 0; s <= (x1 - x0) + (z1 - z0); s++) {
			for (int y = Y0; y <= Y1; y++) {
				for (int i = 0; i <= s; i++) {
					int lx = i, lz = s - i;
					if (lx > x1 - x0 || lz > z1 - z0) continue;
					int wx = flip ? x1 - lx : x0 + lx;
					int wz = z0 + lz;
					int v = at(wx, y, wz);
					if (v == 0) continue;
					draw(img, k, lx, y, lz, wx, wz, v, ou, ov);
				}
			}
		}
		ImageIO.write(img, "png", new File(a[3]));
	}

	static BufferedImage load(Map<String, BufferedImage> c, String f) throws IOException {
		BufferedImage b = c.get(f);
		if (b == null) {
			File file = new File(f);
			b = file.exists() ? ImageIO.read(file) : null;
			c.put(f, b);
		}
		return b;
	}

	static int kindOf(String id, String st) {
		if (id.equals("water")) return 7;
		if (id.contains("glass_pane") || id.equals("iron_bars")) return 4;
		if (id.endsWith("_slab")) return st.contains("type=top") ? 3 : 2;
		if (id.endsWith("_fence") || id.endsWith("_wall") || id.equals("lightning_rod") || id.equals("lantern") || id.contains("torch") || id.equals("candle") || id.equals("bell") || id.equals("flower_pot")) return 4;
		if (id.endsWith("carpet")) return 6;
		if (id.endsWith("_banner") || id.endsWith("trapdoor")) return 6;
		if (id.equals("short_grass") || id.equals("fern") || id.contains("tall_grass") || id.equals("large_fern") || id.endsWith("mushroom") || id.equals("poppy") || id.equals("dandelion")
				|| id.equals("cornflower") || id.equals("oxeye_daisy") || id.equals("lily_of_the_valley") || id.equals("allium") || id.equals("azure_bluet") || id.equals("sweet_berry_bush")
				|| id.equals("wheat") || id.equals("carrots") || id.equals("potatoes") || id.equals("beetroots") || id.equals("campfire")) return 5;
		return 1;
	}

	static int at(int x, int y, int z) {
		if (Math.abs(x) > F || Math.abs(z) > F || y < Y0 || y > Y1) return 0;
		return g[((x + F) * N + (z + F)) * NY + (y - Y0)];
	}

	static boolean opaque(int x, int y, int z) {
		int v = at(x, y, z);
		return v != 0 && kind[v] == 1 && !pal[v].contains("leaves") && !pal[v].contains("stairs");
	}

	static void draw(BufferedImage img, int k, int lx, int y, int lz, int wx, int wz, int v, int ou, int ov) {
		int kd = kind[v];
		int ex = flip ? -1 : 1; // 화면 오른쪽(+lx)에 해당하는 월드 x 방향
		double y0 = 0, y1 = 1, a0 = 0, a1 = 1;
		if (kd == 2) y1 = 0.5;
		if (kd == 3) y0 = 0.5;
		if (kd == 6) y1 = 0.08;
		if (kd == 7) y1 = 0.88;
		if (kd == 4) { a0 = 0.38; a1 = 0.62; }
		if (kd == 5) {
			// 십자 모양 식물: 가운데 두 장
			face(img, k, lx, y, lz, v, 'x', 0.5, 0, 1, 0, 1, 0.85, sideT[v], ou, ov);
			face(img, k, lx, y, lz, v, 'z', 0.5, 0, 1, 0, 1, 0.75, sideT[v], ou, ov);
			return;
		}
		// 위
		if (!(y1 >= 1 && opaque(wx, y + 1, wz)) || kd != 1)
			face(img, k, lx, y, lz, v, 'y', y1, a0, a1, a0, a1, 1.0, topT[v], ou, ov);
		// +x (화면 오른쪽 아래)
		if (kd != 1 || !opaque(wx + ex, y, wz))
			face(img, k, lx, y, lz, v, 'x', a1, a0, a1, y0, y1, 0.78, sideT[v], ou, ov);
		// +z (화면 왼쪽 아래)
		if (kd != 1 || !opaque(wx, y, wz + 1))
			face(img, k, lx, y, lz, v, 'z', a1, a0, a1, y0, y1, 0.62, sideT[v], ou, ov);
	}

	/** 면 하나를 텍스처로 칠하기. axis 면의 고정값 c, 나머지 두 축 범위 [p0,p1],[q0,q1] */
	static void face(BufferedImage img, int k, int lx, int y, int lz, int v, char axis, double c, double p0, double p1, double q0, double q1, double shade, BufferedImage tex, int ou, int ov) {
		if (tex == null) return;
		int tw = tex.getWidth();
		int steps = Math.max(2, (int) (k * 2.2 * Math.max(p1 - p0, q1 - q0)) + 2);
		for (int i = 0; i < steps; i++) {
			for (int j = 0; j < steps; j++) {
				double p = p0 + (p1 - p0) * (i + 0.5) / steps, q = q0 + (q1 - q0) * (j + 0.5) / steps;
				double X, Y, Z;
				double tu, tv;
				switch (axis) {
					case 'y' -> { X = p; Z = q; Y = c; tu = p; tv = q; }
					case 'x' -> { X = c; Z = p; Y = q; tu = p; tv = 1 - q; }
					default -> { Z = c; X = p; Y = q; tu = p; tv = 1 - q; }
				}
				int tx = Math.min(tw - 1, (int) (tu * tw)), ty = Math.min(tw - 1, (int) (tv * tw));
				int argb = tex.getRGB(tx, ty);
				if ((argb >>> 24) < 100) continue;
				int r = (argb >> 16) & 255, gg = (argb >> 8) & 255, b = argb & 255;
				if (tint[v] >= 0 && !(axis != 'y' && pal[v].startsWith("grass_block") && ty > 4)) {
					r = r * ((tint[v] >> 16) & 255) / 255;
					gg = gg * ((tint[v] >> 8) & 255) / 255;
					b = b * (tint[v] & 255) / 255;
				}
				r = (int) (r * shade);
				gg = (int) (gg * shade);
				b = (int) (b * shade);
				double wx = lx + X, wz = lz + Z, wy = y + Y;
				int u = (int) Math.floor((wx - wz) * k) + ou;
				int vv = (int) Math.floor((wx + wz) * k / 2.0 - (wy - Y0) * k) + ov;
				if (u < 0 || vv < 0 || u >= img.getWidth() || vv >= img.getHeight()) continue;
				int col = (r << 16) | (gg << 8) | b;
				if (kind[v] == 7) {
					int old = img.getRGB(u, vv);
					col = blend(old, col, 0.7);
				}
				img.setRGB(u, vv, col);
			}
		}
	}

	static int blend(int a, int b, double t) {
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bl;
	}
}
