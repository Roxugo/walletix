package pe.edu.upc.walletix.servicesinterfaces;

// US04: recuperar la contraseña con un código enviado al correo
public interface IRecuperacionContrasenaService {

    // Resultado de restablecer la contraseña; el controller lo traduce a un mensaje y un código HTTP
    enum Resultado { RESTABLECIDA, CODIGO_INVALIDO, CODIGO_INCORRECTO, CONTRASENA_CORTA }

    // Genera un código y lo envía si el correo pertenece a una cuenta activa.
    // No avisa si el correo existe o no, para que nadie pueda averiguar qué correos están registrados.
    void solicitar(String correo);

    Resultado restablecer(String correo, String codigo, String contrasenaNueva);
}
