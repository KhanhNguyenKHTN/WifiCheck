package vn.wificheck.app;

public final class CredentialsTest {
    public static void main(String[] args) {
        assert !Credentials.validName("");
        assert Credentials.validName("Wi-Fi của tôi");
        assert Credentials.validName("x".repeat(32));
        assert !Credentials.validName("x".repeat(33));
        assert !Credentials.validName("ế".repeat(11));
        assert Credentials.validName(" x ");
        assert !Credentials.validName("a\0b");
        assert !Credentials.validPassword("", true);
        assert Credentials.validPassword("1234", true);
        assert !Credentials.validPassword("1234567", false);
        assert Credentials.validPassword(" 123456 ", false);
        assert Credentials.validPassword("x".repeat(63), false);
        assert !Credentials.validPassword("x".repeat(64), false);
        assert !Credentials.validPassword("x".repeat(64), true);
        assert !Credentials.validPassword("12345678\n", false);
        assert !Credentials.validPassword("mật khẩu", false);
        System.out.println("16 input checks passed");
    }
}