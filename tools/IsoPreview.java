import java.awt.*; import java.awt.geom.*; import java.awt.image.BufferedImage; import java.io.File; import java.lang.reflect.*;
/** Renders every business building from IsoArt onto a sheet: java tools/IsoPreview.java out.png [biz] */
public class IsoPreview {
    public static void main(String[] a) throws Exception {
        String base = "app/src/main/java/in/bharatempire/game/IsoArt.java";
        File tmp = new File("/tmp/isoprev"); tmp.mkdirs(); new File(tmp, "in/bharatempire/game").mkdirs();
        java.nio.file.Files.copy(new File(base).toPath(), new File(tmp, "in/bharatempire/game/IsoArt.java").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        javax.tools.JavaCompiler jc = javax.tools.ToolProvider.getSystemJavaCompiler();
        if (jc.run(null, null, null, "-d", tmp.getPath(), new File(tmp, "in/bharatempire/game/IsoArt.java").getPath()) != 0) System.exit(2);
        java.net.URLClassLoader cl = new java.net.URLClassLoader(new java.net.URL[]{tmp.toURI().toURL()});
        Class<?> art = cl.loadClass("in.bharatempire.game.IsoArt"), sink = cl.loadClass("in.bharatempire.game.IsoArt$Sink");
        Method draw = art.getDeclaredMethod("draw", sink, int.class, int.class); draw.setAccessible(true);
        int W = 256, H = 530, only = a.length > 1 ? Integer.parseInt(a[1]) : -1;
        int rows = only >= 0 ? 1 : 12, sc = 1;
        BufferedImage sheet = new BufferedImage(W * 4, H * rows, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics(); g.setColor(new Color(0x8fcb6e)); g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        for (int b = 0; b < 12; b++) { if (only >= 0 && b != only) continue; for (int s = 1; s <= 4; s++) {
            final Graphics2D gg = (Graphics2D) g.create(); gg.translate((s - 1) * W, (only >= 0 ? 0 : b) * H); gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Object sk = Proxy.newProxyInstance(cl, new Class<?>[]{sink}, (p, m, ar) -> {
                switch (m.getName()) {
                    case "poly": { float[] xy = (float[]) ar[1]; Path2D.Float pa = new Path2D.Float(); pa.moveTo(xy[0], xy[1]); for (int i = 2; i < xy.length; i += 2) pa.lineTo(xy[i], xy[i + 1]); pa.closePath(); gg.setColor(new Color((Integer) ar[0], true)); gg.fill(pa); break; }
                    case "line": gg.setColor(new Color((Integer) ar[0], true)); gg.setStroke(new BasicStroke((Float) ar[1], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); gg.draw(new Line2D.Float((Float) ar[2], (Float) ar[3], (Float) ar[4], (Float) ar[5])); break;
                    case "oval": { float cx = (Float) ar[1], cy = (Float) ar[2], rx = (Float) ar[3], ry = (Float) ar[4]; gg.setColor(new Color((Integer) ar[0], true)); gg.fill(new Ellipse2D.Float(cx - rx, cy - ry, 2 * rx, 2 * ry)); break; }
                }
                return null; });
            draw.invoke(null, sk, b, s); } }
        javax.imageio.ImageIO.write(sheet, "png", new File(a[0]));
    }
}
