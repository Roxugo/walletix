package pe.edu.upc.walletix.integracion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upc.walletix.servicesinterfaces.IRolService;
import pe.edu.upc.walletix.servicesinterfaces.IUsuarioService;
import pe.edu.upc.walletix.soporte.ApiPruebas;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de INTEGRACIÓN: al eliminar una cuenta se liberan su correo y su teléfono (son únicos),
// así la persona puede volver a registrarse con ellos. Antes quedaban bloqueados para siempre.
@SpringBootTest
@AutoConfigureMockMvc
class CuentaEliminadaTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private IRolService rolService;

    private ApiPruebas api;

    @BeforeEach
    void preparar() {
        api = new ApiPruebas(mockMvc, usuarioService, rolService);
    }

    @Test
    @DisplayName("Después de eliminar su cuenta, la persona puede registrarse de nuevo con el mismo correo y teléfono")
    void volverARegistrarse() throws Exception {
        int n = api.siguiente();
        String correo = "eliminada" + n + "@walletix.test";
        String json = api.jsonUsuario(correo, n);
        api.registrar(json).andExpect(status().isCreated());
        String token = api.login(correo);
        int id = api.idDe(correo);

        mockMvc.perform(delete("/usuarios/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // La cuenta eliminada ya no inicia sesión...
        api.intentarLogin(correo, ApiPruebas.CONTRASENA).andExpect(status().isUnauthorized());
        // ...pero su correo y su teléfono quedan libres para una cuenta nueva
        api.registrar(json).andExpect(status().isCreated());
        api.login(correo);
    }

    @Test
    @DisplayName("Mientras la cuenta existe, su correo sigue sin poder repetirse")
    void correoActivoSigueUnico() throws Exception {
        int n = api.siguiente();
        String correo = "activa" + n + "@walletix.test";
        api.registrar(api.jsonUsuario(correo, n)).andExpect(status().isCreated());
        api.registrar(api.jsonUsuario(correo, api.siguiente())).andExpect(status().isConflict());
    }
}
