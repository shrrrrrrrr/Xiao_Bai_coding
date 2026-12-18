package com.xiaobai.ide.ui;

import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * 极简 SVG path 解析器：把 {@code d="M... C... Z"} 转成 Java2D 的 {@link Path2D}。
 *
 * <p>Ant Design 的图标数据是标准 SVG path，会用到 {@code M L H V C S Q T A Z}
 * 及其小写（相对坐标）形式，其中 {@code A}（椭圆弧）Java2D 没有直接对应指令，
 * 这里按 W3C 规范折算成 {@link Arc2D} 后再取扁平的贝塞尔近似。</p>
 *
 * <p>为什么不引 Batik：本项目承诺零第三方依赖，而这里只用到 path 的一个子集，
 * 自己实现约 200 行，反而更可控、也更好讲。</p>
 */
final class SvgPath {

    private SvgPath() {
    }

    /**
     * 解析 SVG path 数据。
     *
     * @param d SVG 的 d 属性
     * @return 绝对坐标的 Path2D
     */
    static Path2D.Double parse(String d) {
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        if (d == null || d.isEmpty()) {
            return path;
        }
        List<Double> numbers = new ArrayList<Double>();
        List<Character> commands = new ArrayList<Character>();
        int i = 0;
        int n = d.length();
        char current = 0;
        double cx = 0;
        double cy = 0;
        double startX = 0;
        double startY = 0;
        double lastCtrlX = 0;
        double lastCtrlY = 0;
        char lastCommand = 0;

        while (i < n) {
            char c = d.charAt(i);
            if (Character.isLetter(c)) {
                if (c == 'Z' || c == 'z') {
                    path.closePath();
                    cx = startX;
                    cy = startY;
                    i++;
                    lastCommand = c;
                    continue;
                }
                current = c;
                i++;
                numbers.clear();
                // 读取本命令的所有参数
                while (i < n) {
                    char ch = d.charAt(i);
                    if (Character.isWhitespace(ch) || ch == ',') {
                        i++;
                        continue;
                    }
                    if (Character.isLetter(ch) && ch != 'e' && ch != 'E') {
                        break;
                    }
                    int start = i;
                    if (ch == '+' || ch == '-') {
                        i++;
                    }
                    while (i < n && (Character.isDigit(d.charAt(i)) || d.charAt(i) == '.')) {
                        i++;
                    }
                    if (i < n && (d.charAt(i) == 'e' || d.charAt(i) == 'E')) {
                        i++;
                        if (i < n && (d.charAt(i) == '+' || d.charAt(i) == '-')) {
                            i++;
                        }
                        while (i < n && Character.isDigit(d.charAt(i))) {
                            i++;
                        }
                    }
                    if (i > start) {
                        try {
                            numbers.add(Double.valueOf(d.substring(start, i)));
                        } catch (NumberFormatException ignored) {
                            // 跳过异常片段
                        }
                    } else {
                        i++;
                    }
                }
                // 逐组消费（同一命令可重复出现多组参数）
                int index = 0;
                boolean first = true;
                while (index < numbers.size()) {
                    char cmd = current;
                    if (!first) {
                        // M 之后的隐式命令是 L，m 之后是 l
                        if (cmd == 'M') {
                            cmd = 'L';
                        } else if (cmd == 'm') {
                            cmd = 'l';
                        }
                    }
                    int need = paramCount(cmd);
                    if (index + need > numbers.size()) {
                        break;
                    }
                    switch (cmd) {
                        case 'M':
                            cx = numbers.get(index);
                            cy = numbers.get(index + 1);
                            path.moveTo(cx, cy);
                            startX = cx;
                            startY = cy;
                            break;
                        case 'm':
                            cx += numbers.get(index);
                            cy += numbers.get(index + 1);
                            path.moveTo(cx, cy);
                            startX = cx;
                            startY = cy;
                            break;
                        case 'L':
                            cx = numbers.get(index);
                            cy = numbers.get(index + 1);
                            path.lineTo(cx, cy);
                            break;
                        case 'l':
                            cx += numbers.get(index);
                            cy += numbers.get(index + 1);
                            path.lineTo(cx, cy);
                            break;
                        case 'H':
                            cx = numbers.get(index);
                            path.lineTo(cx, cy);
                            break;
                        case 'h':
                            cx += numbers.get(index);
                            path.lineTo(cx, cy);
                            break;
                        case 'V':
                            cy = numbers.get(index);
                            path.lineTo(cx, cy);
                            break;
                        case 'v':
                            cy += numbers.get(index);
                            path.lineTo(cx, cy);
                            break;
                        case 'C': {
                            double x1 = numbers.get(index);
                            double y1 = numbers.get(index + 1);
                            double x2 = numbers.get(index + 2);
                            double y2 = numbers.get(index + 3);
                            double x = numbers.get(index + 4);
                            double y = numbers.get(index + 5);
                            path.curveTo(x1, y1, x2, y2, x, y);
                            lastCtrlX = x2;
                            lastCtrlY = y2;
                            cx = x;
                            cy = y;
                            break;
                        }
                        case 'c': {
                            double x1 = cx + numbers.get(index);
                            double y1 = cy + numbers.get(index + 1);
                            double x2 = cx + numbers.get(index + 2);
                            double y2 = cy + numbers.get(index + 3);
                            double x = cx + numbers.get(index + 4);
                            double y = cy + numbers.get(index + 5);
                            path.curveTo(x1, y1, x2, y2, x, y);
                            lastCtrlX = x2;
                            lastCtrlY = y2;
                            cx = x;
                            cy = y;
                            break;
                        }
                        case 'S':
                        case 's': {
                            boolean rel = cmd == 's';
                            double x1 = reflects(lastCommand, lastCtrlX, cx, lastCtrlY, cy, true);
                            double y1 = reflects(lastCommand, lastCtrlY, cy, lastCtrlX, cx, false);
                            double x2 = rel ? cx + numbers.get(index) : numbers.get(index);
                            double y2 = rel ? cy + numbers.get(index + 1) : numbers.get(index + 1);
                            double x = rel ? cx + numbers.get(index + 2) : numbers.get(index + 2);
                            double y = rel ? cy + numbers.get(index + 3) : numbers.get(index + 3);
                            path.curveTo(x1, y1, x2, y2, x, y);
                            lastCtrlX = x2;
                            lastCtrlY = y2;
                            cx = x;
                            cy = y;
                            break;
                        }
                        case 'Q':
                        case 'q': {
                            boolean rel = cmd == 'q';
                            double qx = rel ? cx + numbers.get(index) : numbers.get(index);
                            double qy = rel ? cy + numbers.get(index + 1) : numbers.get(index + 1);
                            double x = rel ? cx + numbers.get(index + 2) : numbers.get(index + 2);
                            double y = rel ? cy + numbers.get(index + 3) : numbers.get(index + 3);
                            path.quadTo(qx, qy, x, y);
                            lastCtrlX = qx;
                            lastCtrlY = qy;
                            cx = x;
                            cy = y;
                            break;
                        }
                        case 'T':
                        case 't': {
                            boolean rel = cmd == 't';
                            double qx = reflects(lastCommand, lastCtrlX, cx, lastCtrlY, cy, true);
                            double qy = reflects(lastCommand, lastCtrlY, cy, lastCtrlX, cx, false);
                            double x = rel ? cx + numbers.get(index) : numbers.get(index);
                            double y = rel ? cy + numbers.get(index + 1) : numbers.get(index + 1);
                            path.quadTo(qx, qy, x, y);
                            lastCtrlX = qx;
                            lastCtrlY = qy;
                            cx = x;
                            cy = y;
                            break;
                        }
                        case 'A':
                        case 'a': {
                            boolean rel = cmd == 'a';
                            double rx = numbers.get(index);
                            double ry = numbers.get(index + 1);
                            double rotation = numbers.get(index + 2);
                            boolean largeArc = numbers.get(index + 3) != 0;
                            boolean sweep = numbers.get(index + 4) != 0;
                            double x = rel ? cx + numbers.get(index + 5) : numbers.get(index + 5);
                            double y = rel ? cy + numbers.get(index + 6) : numbers.get(index + 6);
                            arcTo(path, cx, cy, rx, ry, rotation, largeArc, sweep, x, y);
                            cx = x;
                            cy = y;
                            break;
                        }
                        default:
                            break;
                    }
                    lastCommand = cmd;
                    index += need;
                    first = false;
                }
            } else {
                i++;
            }
        }
        return path;
    }

    /** S/T 的反射控制点：只有上一条命令同类时才反射。 */
    private static double reflects(char lastCommand, double lastCtrl, double current,
                                   double unusedCtrl, double unusedCurrent, boolean horizontal) {
        char upper = Character.toUpperCase(lastCommand);
        boolean sameFamily = horizontal
                ? (upper == 'C' || upper == 'S')
                : (upper == 'C' || upper == 'S');
        if (!sameFamily) {
            return current;
        }
        return 2 * current - lastCtrl;
    }

    private static int paramCount(char cmd) {
        switch (Character.toUpperCase(cmd)) {
            case 'M':
            case 'L':
            case 'T':
                return 2;
            case 'H':
            case 'V':
                return 1;
            case 'C':
                return 6;
            case 'S':
            case 'Q':
                return 4;
            case 'A':
                return 7;
            default:
                return 0;
        }
    }

    /**
     * 椭圆弧转贝塞尔：按 SVG 规范（F.6.5）把端点参数转成中心参数，
     * 再用 {@link Arc2D} 的扁平化路径追加到 Path2D。
     */
    private static void arcTo(Path2D.Double path, double x1, double y1, double rx, double ry,
                              double rotationDeg, boolean largeArc, boolean sweep, double x2, double y2) {
        if (rx == 0 || ry == 0) {
            path.lineTo(x2, y2);
            return;
        }
        rx = Math.abs(rx);
        ry = Math.abs(ry);
        double phi = Math.toRadians(rotationDeg);
        double cosPhi = Math.cos(phi);
        double sinPhi = Math.sin(phi);

        double dx2 = (x1 - x2) / 2.0;
        double dy2 = (y1 - y2) / 2.0;
        double x1p = cosPhi * dx2 + sinPhi * dy2;
        double y1p = -sinPhi * dx2 + cosPhi * dy2;

        double lambda = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry);
        if (lambda > 1) {
            double scale = Math.sqrt(lambda);
            rx *= scale;
            ry *= scale;
        }

        double sign = largeArc == sweep ? -1 : 1;
        double numerator = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p;
        double denominator = rx * rx * y1p * y1p + ry * ry * x1p * x1p;
        double coef = sign * Math.sqrt(Math.max(0, numerator / denominator));
        double cxp = coef * (rx * y1p / ry);
        double cyp = coef * -(ry * x1p / rx);

        double cx = cosPhi * cxp - sinPhi * cyp + (x1 + x2) / 2.0;
        double cy = sinPhi * cxp + cosPhi * cyp + (y1 + y2) / 2.0;

        double theta1 = angle(1, 0, (x1p - cxp) / rx, (y1p - cyp) / ry);
        double deltaTheta = angle((x1p - cxp) / rx, (y1p - cyp) / ry,
                (-x1p - cxp) / rx, (-y1p - cyp) / ry);
        if (!sweep && deltaTheta > 0) {
            deltaTheta -= 2 * Math.PI;
        } else if (sweep && deltaTheta < 0) {
            deltaTheta += 2 * Math.PI;
        }

        // 用多段三次贝塞尔逼近（每 90° 一段），精度足够图标尺寸
        int segments = Math.max(1, (int) Math.ceil(Math.abs(deltaTheta) / (Math.PI / 2)));
        double step = deltaTheta / segments;
        double t = 4.0 / 3.0 * Math.tan(step / 4.0);

        double cosT1 = Math.cos(theta1);
        double sinT1 = Math.sin(theta1);
        for (int i = 0; i < segments; i++) {
            double theta2 = theta1 + step;
            double cosT2 = Math.cos(theta2);
            double sinT2 = Math.sin(theta2);

            double p1x = cosPhi * rx * cosT1 - sinPhi * ry * sinT1 + cx;
            double p1y = sinPhi * rx * cosT1 + cosPhi * ry * sinT1 + cy;
            double p2x = cosPhi * rx * cosT2 - sinPhi * ry * sinT2 + cx;
            double p2y = sinPhi * rx * cosT2 + cosPhi * ry * sinT2 + cy;

            double c1x = p1x - t * (cosPhi * rx * sinT1 + sinPhi * ry * cosT1);
            double c1y = p1y - t * (sinPhi * rx * sinT1 - cosPhi * ry * cosT1);
            double c2x = p2x + t * (cosPhi * rx * sinT2 + sinPhi * ry * cosT2);
            double c2y = p2y + t * (sinPhi * rx * sinT2 - cosPhi * ry * cosT2);

            if (i == 0) {
                path.lineTo(p1x, p1y);
            }
            path.curveTo(c1x, c1y, c2x, c2y, p2x, p2y);

            theta1 = theta2;
            cosT1 = cosT2;
            sinT1 = sinT2;
        }
    }

    /** 两向量夹角（带符号）。 */
    private static double angle(double ux, double uy, double vx, double vy) {
        double dot = ux * vx + uy * vy;
        double len = Math.sqrt((ux * ux + uy * uy) * (vx * vx + vy * vy));
        if (len == 0) {
            return 0;
        }
        double value = Math.max(-1, Math.min(1, dot / len));
        double sign = (ux * vy - uy * vx) < 0 ? -1 : 1;
        return sign * Math.acos(value);
    }
}
