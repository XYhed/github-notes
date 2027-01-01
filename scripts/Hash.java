import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class Hash {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        System.out.println("new=" + encoder.encode("123456"));
        if (args.length > 0) {
            System.out.println("matches=" + encoder.matches("123456", args[0]));
        }
    }
}