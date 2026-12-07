package com.servitech.vista;

import com.servitech.controlador.LoginController;
import com.servitech.modelo.Usuario;
import com.servitech.util.IconUtil;
import com.servitech.util.Iconos;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Pantalla de acceso al sistema (3.1 del documento de diseno).
 * Valida usuario/contrasena y, segun el perfil elegido, abre el MainFrame
 * con el menu y los permisos correspondientes (RQF04).
 */
public class LoginFrame extends JFrame {

    private static final Color AZUL_MARINO = new Color(0x1B3A6B);
    private static final Color AZUL_MEDIO = new Color(0x2E6FBA);
    private static final Color BLANCO_HUMO = new Color(0xEEF3F9);
    private static final Color ROJO_SUAVE = new Color(0xE05252);

    private final JTextField txtUsuario = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();
    private final JRadioButton rbRecepcionista = new JRadioButton("Recepcionista");
    private final JRadioButton rbTecnico = new JRadioButton("Tecnico");
    private final JLabel lblMensaje = new JLabel(" ");

    private final LoginController controlador = new LoginController();

    public LoginFrame() {
        super("ServiTech Taller - Iniciar sesion");
        construirInterfaz();
    }

    private void construirInterfaz() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(460, 540);
        setLocationRelativeTo(null);
        setResizable(false);
        ImageIcon icono = cargarIconoApp(256);
        if (icono != null) {
            setIconImage(icono.getImage());
        }

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(BLANCO_HUMO);
        setContentPane(raiz);

        // --- Encabezado con el logo ---
        JPanel encabezado = new JPanel();
        encabezado.setBackground(AZUL_MARINO);
        encabezado.setPreferredSize(new Dimension(0, 145));
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        JLabel lblLogo = new JLabel(cargarIconoApp(64));
        lblLogo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblTitulo = new JLabel("ServiTech Taller");
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lblSubtitulo = new JLabel("Sistema de gestion para talleres de reparacion electronica");
        lblSubtitulo.setForeground(new Color(0xEEF3F9));
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSubtitulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        encabezado.add(Box.createVerticalStrut(22));
        encabezado.add(lblLogo);
        encabezado.add(Box.createVerticalStrut(7));
        encabezado.add(lblTitulo);
        encabezado.add(Box.createVerticalStrut(3));
        encabezado.add(lblSubtitulo);
        raiz.add(encabezado, BorderLayout.NORTH);
        
        

        // --- Formulario ---
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(24, 48, 20, 48));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel bienvenida = new JLabel("Iniciar sesión");
        bienvenida.setFont(new Font("Segoe UI", Font.BOLD, 19));
        bienvenida.setForeground(AZUL_MARINO);
        bienvenida.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(bienvenida);
        form.add(Box.createVerticalStrut(16));

        form.add(etiqueta("Usuario"));
        txtUsuario.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        form.add(txtUsuario);
        form.add(Box.createVerticalStrut(14));

        form.add(etiqueta("Contrasena"));
        txtPassword.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        form.add(txtPassword);
        form.add(Box.createVerticalStrut(14));

        form.add(etiqueta("Perfil"));
        JPanel panelPerfil = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        panelPerfil.setOpaque(false);
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(rbRecepcionista);
        grupo.add(rbTecnico);
        rbRecepcionista.setOpaque(false);
        rbTecnico.setOpaque(false);
        Icon iconoOpcion = UIManager.getIcon("ServiTech.radioIcon");
        if (iconoOpcion != null) {
            rbRecepcionista.setIcon(iconoOpcion);
            rbRecepcionista.setSelectedIcon(iconoOpcion);
            rbTecnico.setIcon(iconoOpcion);
            rbTecnico.setSelectedIcon(iconoOpcion);
        }
        rbRecepcionista.setSelected(true);
        panelPerfil.add(rbRecepcionista);
        panelPerfil.add(rbTecnico);
        panelPerfil.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(panelPerfil);
        form.add(Box.createVerticalStrut(18));

        JButton btnIngresar = new com.servitech.util.BotonRedondeado("Iniciar sesion");
        btnIngresar.setBackground(AZUL_MEDIO);
        btnIngresar.setForeground(Color.WHITE);
        btnIngresar.setFocusPainted(false);
        btnIngresar.setBorderPainted(false);
        btnIngresar.setOpaque(false);
        btnIngresar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnIngresar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnIngresar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnIngresar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btnIngresar.addActionListener(e -> intentarLogin());
        form.add(btnIngresar);
        form.add(Box.createVerticalStrut(8));

        lblMensaje.setForeground(ROJO_SUAVE);
        lblMensaje.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblMensaje.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(lblMensaje);

        raiz.add(form, BorderLayout.CENTER);

        // Evento de teclado: presionar Enter en el campo de contrasena intenta el login
        txtPassword.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) intentarLogin();
            }
        });
        txtUsuario.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) txtPassword.requestFocus();
            }
        });

        com.servitech.util.VentanaModerna.instalar(this);
    }

    private ImageIcon cargarIconoApp(int tamaño) {
    java.net.URL recurso = getClass().getResource("/icons/app_icon.png");

        if (recurso == null) {
            System.err.println("No se encontró /icons/app_icon.png");
            return null;
        }

        Image imagen = new ImageIcon(recurso)
                .getImage()
                .getScaledInstance(tamaño, tamaño, Image.SCALE_SMOOTH);

        return new ImageIcon(imagen);
    }

    private JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(new Color(0x5C6B7A));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void intentarLogin() {
        String usuario = txtUsuario.getText().trim();
        String password = new String(txtPassword.getPassword());
        try {
            Usuario u = controlador.iniciarSesion(usuario, password);
            if (u == null) {
                lblMensaje.setText("Usuario o contrasena incorrectos.");
                return;
            }
            boolean perfilCoincide = (u.esRecepcionista() && rbRecepcionista.isSelected())
                    || (u.esTecnico() && rbTecnico.isSelected());
            if (!perfilCoincide) {
                lblMensaje.setText("El perfil seleccionado no corresponde a este usuario.");
                return;
            }
            JOptionPane.showMessageDialog(this,
                    "Bienvenido/a, " + u.getNombreMostrar() + ".",
                    "Acceso correcto", JOptionPane.INFORMATION_MESSAGE);
            new MainFrame(u).setVisible(true);
            dispose();
        } catch (IllegalArgumentException ex) {
            lblMensaje.setText(ex.getMessage());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo conectar a la base de datos:\n" + ex.getMessage(),
                    "Error de conexion", JOptionPane.ERROR_MESSAGE);
        }
    }
}

