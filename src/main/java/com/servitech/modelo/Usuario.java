package com.servitech.modelo;

/**
 * Cuenta de acceso al sistema. No forma parte del diagrama de clases minimo
 * de la propuesta, pero es necesaria para cubrir el login y los permisos por
 * perfil (RQF04, RQNF03).
 */
public class Usuario {

    private int idUsuario;
    private String nombreUsuario;
    private String passwordHash;
    private String rol; // "RECEPCIONISTA" o "TECNICO"
    private String nombreMostrar;
    private Integer idTecnico;
    private boolean activo;

    public Usuario() { }

    public Usuario(int idUsuario, String nombreUsuario, String rol, String nombreMostrar, Integer idTecnico) {
        this.idUsuario = idUsuario;
        this.nombreUsuario = nombreUsuario;
        this.rol = rol;
        this.nombreMostrar = nombreMostrar;
        this.idTecnico = idTecnico;
        this.activo = true;
    }

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }

    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public String getNombreMostrar() { return nombreMostrar; }
    public void setNombreMostrar(String nombreMostrar) { this.nombreMostrar = nombreMostrar; }

    public Integer getIdTecnico() { return idTecnico; }
    public void setIdTecnico(Integer idTecnico) { this.idTecnico = idTecnico; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public boolean esTecnico() { return "TECNICO".equals(rol); }
    public boolean esRecepcionista() { return "RECEPCIONISTA".equals(rol); }
}
