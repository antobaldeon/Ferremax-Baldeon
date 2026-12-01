package com.ferremax.ferremax_api_baldeon;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import org.springframework.web.bind.MethodArgumentNotValidException;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/despachos")
public class DespachoController {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    private final DespachoRepository repositorio;

    public DespachoController(DespachoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public ListadoDespachos listar(
            @RequestParam(name = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        LocalDate fechaConsulta = fecha == null ? LocalDate.now(ZONA_LIMA) : fecha;
        List<DespachoDto> contenido = repositorio.findByFechaDespachoOrderByIdAsc(fechaConsulta)
                .stream()
                .map(DespachoDto::desde)
                .toList();
        return new ListadoDespachos(contenido, 1, contenido.size());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<DespachoDto> registrar(@Valid @RequestBody Solicitud solicitud) {
        Despacho despacho = new Despacho(solicitud.producto(), solicitud.cantidad(), solicitud.almacen(),
                solicitud.fechaDespacho(), solicitud.destinatario());
        return ResponseEntity.status(201).body(DespachoDto.desde(repositorio.save(despacho)));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<?> editar(@PathVariable Long id, @Valid @RequestBody Solicitud solicitud) {
        Despacho despacho = repositorio.buscarParaModificar(id).orElse(null);
        if (despacho == null) {
            return ResponseEntity.status(404).body(Map.of("mensaje", "El despacho no existe"));
        }
        if ("EN_RUTA".equals(despacho.getEstado())) {
            return ResponseEntity.status(409).body(Map.of("mensaje", "El despacho ya salio a ruta y no se puede editar"));
        }
        despacho.actualizar(solicitud.producto(), solicitud.cantidad(), solicitud.almacen(),
                solicitud.fechaDespacho(), solicitud.destinatario());
        return ResponseEntity.ok(DespachoDto.desde(despacho));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        Despacho despacho = repositorio.buscarParaModificar(id).orElse(null);
        if (despacho == null) {
            return ResponseEntity.status(404).body(Map.of("mensaje", "El despacho no existe"));
        }
        if ("EN_RUTA".equals(despacho.getEstado())) {
            return ResponseEntity.status(409).body(Map.of("mensaje", "El despacho ya salio a ruta y no se puede eliminar"));
        }
        repositorio.delete(despacho);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> datoInvalido(MethodArgumentNotValidException error) {
        var campo = error.getBindingResult().getFieldErrors().getFirst();
        String nombre = "fechaDespacho".equals(campo.getField()) ? "fecha_despacho" : campo.getField();
        return ResponseEntity.badRequest().body(Map.of("campo", nombre, "mensaje", campo.getDefaultMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> solicitudIlegible() {
        return ResponseEntity.badRequest().body(Map.of("mensaje", "Revisa el formato de los datos enviados"));
    }

    public record Solicitud(
            @NotBlank(message = "Escribe el producto") String producto,
            @NotNull(message = "Escribe la cantidad")
            @Min(value = 1, message = "La cantidad debe estar entre 1 y 500 unidades")
            @Max(value = 500, message = "La cantidad debe estar entre 1 y 500 unidades") Integer cantidad,
            @NotBlank(message = "Selecciona un almacen")
            @Pattern(regexp = "CENTRAL|SUR", message = "Selecciona un almacen registrado") String almacen,
            @JsonProperty("fecha_despacho")
            @NotNull(message = "Indica la fecha del despacho") LocalDate fechaDespacho,
            @NotBlank(message = "Escribe el destinatario") String destinatario) {
    }

    public record ListadoDespachos(List<DespachoDto> contenido, int pagina, int total) {
    }

    public record DespachoDto(Long id, String producto, int cantidad, String almacen,
            @JsonProperty("fecha_despacho") LocalDate fechaDespacho, String destinatario, String estado) {

        static DespachoDto desde(Despacho despacho) {
            return new DespachoDto(despacho.getId(), despacho.getProducto(), despacho.getCantidad(),
                    despacho.getAlmacen(), despacho.getFechaDespacho(), despacho.getDestinatario(),
                    despacho.getEstado());
        }
    }
}
