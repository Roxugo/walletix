package pe.edu.upc.walletix.integracion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upc.walletix.servicesinterfaces.IRolService;
import pe.edu.upc.walletix.servicesinterfaces.IUsuarioService;
import pe.edu.upc.walletix.soporte.ApiPruebas;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de INTEGRACIÓN de la edad mínima: Walletix es para mayores de edad (18 años),
// tanto al registrarse como al editar el perfil.
@SpringBootTest
@AutoConfigureMockMvc
class EdadMinimaTests {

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

    // JSON de registro con la fecha de nacimiento indicada
    private String jsonConNacimiento(int n, LocalDate nacimiento) {
        return api.jsonUsuario("edad" + n + "@walletix.test", n).replace("2000-01-01", nacimiento.toString());
    }

    @Test
    @DisplayName("Un menor de 18 años no puede registrarse")
    void menorNoSeRegistra() throws Exception {
        int n = api.siguiente();
        LocalDate diecisieteAnios = LocalDate.now().minusYears(18).plusDays(1); // cumple 18 mañana
        api.registrar(jsonConNacimiento(n, diecisieteAnios))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("18")));
    }

    @Test
    @DisplayName("Quien cumple 18 años hoy sí puede registrarse")
    void cumple18HoySeRegistra() throws Exception {
        int n = api.siguiente();
        api.registrar(jsonConNacimiento(n, LocalDate.now().minusYears(18))).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Al editar el perfil tampoco se puede poner una edad menor de 18")
    void perfilNoAceptaMenor() throws Exception {
        String correo = api.registrarUsuario();
        String token = api.login(correo);
        int id = api.idDe(correo);
        String json = api.jsonUsuario(correo, id).replace("2000-01-01", LocalDate.now().minusYears(10).toString())
                .replaceFirst("\\{", "{\"idUsuario\":" + id + ",");
        mockMvc.perform(put("/usuarios/actualiza").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("18")));
    }
}
