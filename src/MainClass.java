import expr.Func;

import java.util.Scanner;

public class MainClass {
    public static void main(final String[] args) {
        Scanner scanner = new Scanner(System.in);
        int n = scanner.nextInt();
        scanner.nextLine();
        Func f;
        if (n == 1) {
            String fx = scanner.nextLine();
            f = new Func(fx.replaceAll("\\s", "").substring(5));
        } else {
            f = new Func("x");
        }
        int nc = scanner.nextInt();
        scanner.nextLine();
        Pre pre;
        if (nc == 0) {
            String input = scanner.nextLine();
            pre = new Pre(input, f);
        } else {
            Func[] funchoose = new Func[6];
            String f0 = scanner.nextLine().replaceAll("\\s", "");
            int n0 = f0.charAt(2) - '0';
            Pre pre0 = new Pre(f0.substring(8), f);
            Run run0 = new Run(pre0.result());
            funchoose[n0] = new Func(run0.result().toString());

            String f1 = scanner.nextLine().replaceAll("\\s","");
            Pre pre1 = new Pre(f1.substring(8), f);
            Run run1 = new Run(pre1.result());
            funchoose[1 - n0] = new Func(run1.result().toString());
            String fn = scanner.nextLine();
            pre = new Pre(scanner.nextLine(), f, funchoose, fn,8);
        }

        Run run = new Run(pre.result());
        System.out.println(run.result());
    }
}


