package pe.edu.upc.walletix.integracion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pe.edu.upc.walletix.servicesinterfaces.IRolService;
import pe.edu.upc.walletix.servicesinterfaces.IUsuarioService;
import pe.edu.upc.walletix.soporte.ApiPruebas;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Pruebas de INTEGRACIÓN: el tipo de ingreso, la frecuencia y el método de pago solo aceptan
// los valores de las listas de la app. Antes, desde Swagger o Postman, se podía guardar cualquier texto.
@SpringBootTest
@AutoConfigureMockMvc
class ValoresPermitidosTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private IRolService rolService;

    private ApiPruebas api;
    private String token;
    private int idUsuario;

    @BeforeEach
    void preparar() throws Exception {
        api = new ApiPruebas(mockMvc, usuarioService, rolService);
        String correo = api.registrarUsuario();
        token = api.login(correo);
        idUsuario = api.idDe(correo);
    }

    private ResultActions crearIngreso(String tipo, String frecuencia) throws Exception {
        int idCategoria = api.crearCategoria(token, idUsuario, "ingreso");
        String json = """
                {"idUsuario":%d,"idCategoria":%d,"monto":100,"fecha":"%s","tipoIngreso":"%s",
                 "frecuencia":"%s","fuente":"Sueldo"}
                """.formatted(idUsuario, idCategoria, LocalDate.now(), tipo, frecuencia);
        return mockMvc.perform(post("/ingresos/web").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions crearGasto(String metodo) throws Exception {
        int idCategoria = api.crearCategoria(token, idUsuario, "gasto");
        int idComercio = api.crearComercio(api.login(api.registrarAdmin()), idCategoria);
        String json = api.jsonGasto(0, idUsuario, idCategoria, idComercio, "Almuerzo", "20", LocalDate.now())
                .replace("\"tarjeta\"", "\"" + metodo + "\"");
        return mockMvc.perform(post("/gastos/web").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    @DisplayName("Un tipo de ingreso que no es fijo ni variable se rechaza (por ejemplo, el \"string\" de Swagger)")
    void tipoIngresoInvalido() throws Exception {
        crearIngreso("string", "mensual")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("fijo o variable")));
    }

    @Test
    @DisplayName("Una frecuencia fuera de la lista se rechaza")
    void frecuenciaInvalida() throws Exception {
        crearIngreso("fijo", "cada-siglo")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("semanal")));
    }

    @Test
    @DisplayName("Los valores válidos se aceptan aunque vengan en mayúsculas, y se guardan en minúsculas")
    void valoresValidosEnMayusculas() throws Exception {
        crearIngreso("VARIABLE", "Quincenal")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoIngreso").value("variable"))
                .andExpect(jsonPath("$.frecuencia").value("quincenal"));
    }

    @Test
    @DisplayName("Un método de pago fuera de la lista se rechaza")
    void metodoPagoInvalido() throws Exception {
        crearGasto("bitcoin")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("efectivo, tarjeta, yape o transferencia")));
    }

    @Test
    @DisplayName("Un método de pago válido se acepta y se guarda en minúsculas")
    void metodoPagoValido() throws Exception {
        crearGasto("Yape")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.metodoPagoGasto").value("yape"));
    }
}
