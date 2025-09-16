import org.json.JSONObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class LagrangeInterpolation {

    // A simple record to hold a data point (x, y) using BigInteger for large values.
    public record Point(BigInteger x, BigInteger y) {}

    /**
     * Represents a polynomial with BigInteger coefficients.
     * The coefficients are stored in an array where coeffs[i] is the coefficient of x^i.
     */
    static class Polynomial {
        private final BigInteger[] coeffs;

        // Constructor for a constant polynomial (e.g., a number).
        public Polynomial(BigInteger constant) {
            this.coeffs = new BigInteger[]{constant};
        }

        // Constructor from an array of coefficients.
        private Polynomial(BigInteger[] coeffs) {
            this.coeffs = coeffs;
        }

        // Creates a simple polynomial of the form (x - c).
        // The coefficients will be [-c, 1], representing -c*x^0 + 1*x^1.
        public static Polynomial fromRoot(BigInteger c) {
            return new Polynomial(new BigInteger[]{c.negate(), BigInteger.ONE});
        }

        // Multiplies this polynomial by another polynomial.
        public Polynomial multiply(Polynomial other) {
            int newDegree = (this.coeffs.length - 1) + (other.coeffs.length - 1);
            BigInteger[] newCoeffs = new BigInteger[newDegree + 1];
            Arrays.fill(newCoeffs, BigInteger.ZERO);

            for (int i = 0; i < this.coeffs.length; i++) {
                for (int j = 0; j < other.coeffs.length; j++) {
                    newCoeffs[i + j] = newCoeffs[i + j].add(this.coeffs[i].multiply(other.coeffs[j]));
                }
            }
            return new Polynomial(newCoeffs);
        }

        // Multiplies this polynomial by a scalar (a BigInteger).
        public Polynomial multiply(BigInteger scalar) {
            BigInteger[] newCoeffs = new BigInteger[this.coeffs.length];
            for (int i = 0; i < this.coeffs.length; i++) {
                newCoeffs[i] = this.coeffs[i].multiply(scalar);
            }
            return new Polynomial(newCoeffs);
        }
        
        // Divides this polynomial by a scalar (a BigInteger).
        public Polynomial divide(BigInteger scalar) {
            BigInteger[] newCoeffs = new BigInteger[this.coeffs.length];
            for (int i = 0; i < this.coeffs.length; i++) {
                newCoeffs[i] = this.coeffs[i].divide(scalar);
            }
            return new Polynomial(newCoeffs);
        }

        // Adds another polynomial to this one.
        public Polynomial add(Polynomial other) {
            int maxDegree = Math.max(this.coeffs.length, other.coeffs.length);
            BigInteger[] newCoeffs = new BigInteger[maxDegree];
            Arrays.fill(newCoeffs, BigInteger.ZERO);

            for (int i = 0; i < this.coeffs.length; i++) {
                newCoeffs[i] = newCoeffs[i].add(this.coeffs[i]);
            }
            for (int i = 0; i < other.coeffs.length; i++) {
                newCoeffs[i] = newCoeffs[i].add(other.coeffs[i]);
            }
            return new Polynomial(newCoeffs);
        }

        public BigInteger[] getCoefficients() {
            return coeffs;
        }
    }


    public static void main(String[] args) {
        // Specify the path to your JSON file
        String fileName = "input.json";

        try {
            // 1. Read and parse the JSON file
            String content = new String(Files.readAllBytes(Paths.get(fileName)));
            JSONObject json = new JSONObject(content);

            JSONObject keys = json.getJSONObject("keys");
            int n = keys.getInt("n");
            int k = keys.getInt("k");

            System.out.println("Reading data: n=" + n + ", k=" + k + "\n");

            // 2. Decode all points from their given bases
            List<Point> allPoints = new ArrayList<>();
            // Iterate through the keys to ensure order, assuming keys are "1", "2", ...
            List<String> sortedKeys = new ArrayList<>(json.keySet());
            sortedKeys.remove("keys"); // Don't treat "keys" as a data point
            sortedKeys.sort(Comparator.comparingInt(Integer::parseInt));
            
            for (String key : sortedKeys) {
                JSONObject pointData = json.getJSONObject(key);
                int base = Integer.parseInt(pointData.getString("base"));
                String valueStr = pointData.getString("value");

                BigInteger x = new BigInteger(key);
                BigInteger y = new BigInteger(valueStr, base); // Decode value from its base
                allPoints.add(new Point(x, y));
            }
            
            System.out.println("--- Decoded Points ---");
            allPoints.forEach(p -> System.out.println("(" + p.x() + ", " + p.y() + ")"));
            System.out.println("----------------------\n");


            // 3. Select the first k points
            if (allPoints.size() < k) {
                System.out.println("Error: Not enough data points (" + allPoints.size() + ") to select k=" + k + " points.");
                return;
            }
            List<Point> selectedPoints = allPoints.subList(0, k);
            System.out.println("Using the first " + k + " points for interpolation.\n");


            // 4. Apply Lagrange Interpolation formula
            Polynomial totalPolynomial = new Polynomial(BigInteger.ZERO);

            for (int i = 0; i < k; i++) {
                Point currentPoint = selectedPoints.get(i);
                BigInteger yi = currentPoint.y();
                BigInteger xi = currentPoint.x();

                Polynomial numeratorPoly = new Polynomial(BigInteger.ONE);
                BigInteger denominator = BigInteger.ONE;

                for (int j = 0; j < k; j++) {
                    if (i == j) continue;
                    
                    Point otherPoint = selectedPoints.get(j);
                    BigInteger xj = otherPoint.x();

                    // Numerator: product of (x - xj)
                    numeratorPoly = numeratorPoly.multiply(Polynomial.fromRoot(xj));
                    
                    // Denominator: product of (xi - xj)
                    denominator = denominator.multiply(xi.subtract(xj));
                }

                // Calculate the term: yi * (numerator / denominator)
                Polynomial termPolynomial = numeratorPoly.multiply(yi).divide(denominator);
                
                // Add this term to the total polynomial
                totalPolynomial = totalPolynomial.add(termPolynomial);
            }


            // 5. Print the results
            System.out.println("✅ --- Polynomial Coefficients ---");
            BigInteger[] finalCoefficients = totalPolynomial.getCoefficients();
            for (int i = 0; i < finalCoefficients.length; i++) {
                System.out.println("x^" + i + ": " + finalCoefficients[i]);
            }

            System.out.println("\n⚡ --- Constant Term ---");
            BigInteger constantTerm = finalCoefficients[0];
            System.out.println("C = " + constantTerm);

        } catch (IOException e) {
            System.err.println("Error reading file: " + fileName);
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("An error occurred during processing.");
            e.printStackTrace();
        }
    }
}