import org.json.JSONObject;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class SecretCOnly {

    // --------- Exact Fraction over BigInteger ----------
    static class Fraction {
        BigInteger num; // numerator
        BigInteger den; // denominator > 0

        Fraction(BigInteger num, BigInteger den) {
            if (den.signum() == 0) throw new ArithmeticException("Denominator 0");
            // normalize sign to denominator
            if (den.signum() < 0) {
                num = num.negate();
                den = den.negate();
            }
            BigInteger g = num.gcd(den);
            this.num = num.divide(g);
            this.den = den.divide(g);
        }

        static Fraction of(BigInteger n) { return new Fraction(n, BigInteger.ONE); }

        Fraction add(Fraction other) {
            BigInteger n = this.num.multiply(other.den).add(other.num.multiply(this.den));
            BigInteger d = this.den.multiply(other.den);
            return new Fraction(n, d);
        }

        Fraction mul(Fraction other) {
            return new Fraction(this.num.multiply(other.num), this.den.multiply(other.den));
        }

        Fraction mul(BigInteger k) {
            return new Fraction(this.num.multiply(k), this.den);
        }

        Fraction negate() { return new Fraction(this.num.negate(), this.den); }

        boolean isInteger() { return den.equals(BigInteger.ONE); }

        @Override public String toString() {
            return isInteger() ? num.toString() : (num + "/" + den);
        }
    }

    static class Point {
        int x;            // keys are small ints (1..10 etc.)
        BigInteger y;     // can be huge, so BigInteger
        Point(int x, BigInteger y) { this.x = x; this.y = y; }
    }

    // Decode y (base up to 36 supported by BigInteger)
    static BigInteger decode(String value, int base) {
        return new BigInteger(value.toLowerCase(), base);
    }

    public static void main(String[] args) throws IOException {
        // 1) Read JSON file (path from args[0] or default "input.json")
        String path = (args.length > 0) ? args[0] : "input.json";
        String jsonText = Files.readString(Paths.get(path));
        JSONObject root = new JSONObject(jsonText);

        // 2) Collect all (x,y) pairs, decode y
        List<Point> pts = new ArrayList<>();
        for (String key : root.keySet()) {
            if ("keys".equals(key)) continue;
            int x = Integer.parseInt(key);
            JSONObject node = root.getJSONObject(key);
            int base = Integer.parseInt(node.getString("base"));
            String val = node.getString("value");
            BigInteger y = decode(val, base);
            pts.add(new Point(x, y));
        }

        // Sort by x and take first 3 points (enough for quadratic)
        pts.sort(Comparator.comparingInt(p -> p.x));
        if (pts.size() < 3) {
            throw new IllegalArgumentException("Need at least 3 points for a quadratic.");
        }
        Point p0 = pts.get(0), p1 = pts.get(1), p2 = pts.get(2);

        // 3) Compute a, b, c via expanded Lagrange (exact fractions)
        // For i=0..2, with remaining j,k:
        int[] xs = {p0.x, p1.x, p2.x};
        BigInteger[] ys = {p0.y, p1.y, p2.y};

        Fraction A = Fraction.of(BigInteger.ZERO); // coefficient a
        Fraction B = Fraction.of(BigInteger.ZERO); // coefficient b
        Fraction C = Fraction.of(BigInteger.ZERO); // constant c

        for (int i = 0; i < 3; i++) {
            int j = (i + 1) % 3;
            int k = (i + 2) % 3;

            BigInteger xi = BigInteger.valueOf(xs[i]);
            BigInteger xj = BigInteger.valueOf(xs[j]);
            BigInteger xk = BigInteger.valueOf(xs[k]);
            BigInteger yi = ys[i];

            BigInteger Di = xi.subtract(xj).multiply(xi.subtract(xk));         // (xi - xj)(xi - xk)
            Fraction invDi = new Fraction(BigInteger.ONE, Di);                  // 1/Di

            Fraction Ai = invDi;                                                // coeff of x^2
            Fraction Bi = new Fraction(xj.add(xk).negate(), Di);                // - (xj + xk) / Di
            Fraction Ci = new Fraction(xj.multiply(xk), Di);                    // (xj * xk) / Di

            A = A.add(Ai.mul(yi));
            B = B.add(Bi.mul(yi));
            C = C.add(Ci.mul(yi));
        }

        // 4) We *computed* a, b, and c exactly. We only *print c*.
        // Print c as an integer if it simplifies to an integer; else as a fraction.
        if (C.isInteger()) {
            System.out.println(C.num.toString());
        } else {
            System.out.println(C.toString()); // e.g., "123456789/7" if not integral
        }
    }
}
