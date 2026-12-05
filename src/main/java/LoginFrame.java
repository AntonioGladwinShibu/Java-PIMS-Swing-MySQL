import javax.swing.*;
import java.awt.*;
import common.DataAccessException;
import common.ValidationException;
import java.util.Arrays;

public class LoginFrame extends JFrame implements AppConstants {
    private JTextField usernameField;
    private JPasswordField passwordField;


    public LoginFrame() {
        setTitle("🔑 PIMS Login");
        setSize(400, 300);
        getContentPane().setBackground(BACKGROUND_COLOR);
        setLayout(new BorderLayout(20, 20));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JLabel header = new JLabel("Personal Inventory Management", SwingConstants.CENTER);
        header.setFont(SUB_HEADER_FONT);
        header.setForeground(PRIMARY_COLOR);
        header.setBorder(BorderFactory.createEmptyBorder(20, 0, 10, 0));
        add(header, BorderLayout.NORTH);

        JPanel inputPanel = new JPanel(new GridLayout(2, 2, 15, 15));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 30, 10, 30));
        inputPanel.setBackground(BACKGROUND_COLOR);

        inputPanel.add(new JLabel("Username:"));
        usernameField = new JTextField(15);
        inputPanel.add(usernameField);

        inputPanel.add(new JLabel("Password:"));
        passwordField = new JPasswordField(15);
        inputPanel.add(passwordField);

        add(inputPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 25, 20));
        buttonPanel.setBackground(BACKGROUND_COLOR);
        JButton loginBtn = createThemedButton("🔑 Login");
        JButton signupBtn = createThemedButton("✍️ Sign Up");

        buttonPanel.add(loginBtn);
        buttonPanel.add(signupBtn);

        add(buttonPanel, BorderLayout.SOUTH);

        loginBtn.addActionListener(e -> authenticate());
        signupBtn.addActionListener(e -> new SignupFrame().setVisible(true));


    }

    private JButton createThemedButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(PRIMARY_COLOR);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setPreferredSize(new Dimension(130, 35));
        return button;
    }

    private void authenticate() {
        char[] chars = passwordField.getPassword();
        try {
            if (AppContext.getInstance().getAuthService().login(usernameField.getText(), new String(chars))) {
                new DashboardFrame().setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (ValidationException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Login Failed", JOptionPane.ERROR_MESSAGE);
        } catch (DataAccessException | IllegalStateException e) {
            JOptionPane.showMessageDialog(this, "Authentication unavailable. Check database configuration.", "Login Failed", JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(chars, '\0');
            passwordField.setText("");
        }
    }
}
