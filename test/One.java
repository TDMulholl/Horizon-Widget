package ca.horizon.widget;

import org.junit.internal.TextListener;
import org.junit.runner.*;

/** Runs the named tests of RenderTest, so that several machines can share the work. */
public class One {
    public static void main(String[] names) {
        boolean good = true;
        for (String name : names) {
            JUnitCore core = new JUnitCore();
            core.addListener(new TextListener(System.out));
            Result r = core.run(Request.method(RenderTest.class, name));
            good &= r.wasSuccessful() && r.getRunCount() == 1;
        }
        System.exit(good ? 0 : 1);
    }
}
