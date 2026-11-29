package com.creativamente.api.service;

import com.creativamente.api.dto.TareaRequest;
import com.creativamente.api.model.Proyecto;
import com.creativamente.api.model.RolNombre;
import com.creativamente.api.model.Tarea;
import com.creativamente.api.model.Usuario;
import com.creativamente.api.repository.ProyectoRepository;
import com.creativamente.api.repository.TareaRepository;
import com.creativamente.api.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@Transactional
public class TareaService {

    // Estados válidos para el cambio rápido de estado (botón "Iniciar" del especialista)
    private static final Set<String> ESTADOS_VALIDOS = Set.of("Pendiente", "En progreso", "Completada");

    private final TareaRepository tareaRepository;
    private final ProyectoRepository proyectoRepository;
    private final UsuarioRepository usuarioRepository;

    public TareaService(
            TareaRepository tareaRepository,
            ProyectoRepository proyectoRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.tareaRepository = tareaRepository;
        this.proyectoRepository = proyectoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ADMIN y DIRECTOR ven todas las tareas; un ESPECIALISTA solo las suyas
    @Transactional(readOnly = true)
    public List<Tarea> listarParaUsuario(String username) {
        Usuario usuario = buscarUsuario(username);
        if (usuario.getRol() == RolNombre.ROLE_ESPECIALISTA) {
            return tareaRepository.findAll().stream()
                    .filter(t -> esTareaDe(usuario, t))
                    .toList();
        }
        return tareaRepository.findAll();
    }

    // Cambia el estado validando el valor y que un especialista solo modifique tareas propias
    public Tarea actualizarEstadoParaUsuario(Long id, String nuevoEstado, String username) {
        Usuario usuario = buscarUsuario(username);
        Tarea existente = obtenerPorId(id);
        if (usuario.getRol() == RolNombre.ROLE_ESPECIALISTA && !esTareaDe(usuario, existente)) {
            throw new AccessDeniedException("No puedes modificar tareas asignadas a otro especialista");
        }
        String estado = nuevoEstado.trim();
        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new IllegalArgumentException("Estado inválido. Valores permitidos: " + ESTADOS_VALIDOS);
        }
        existente.setEstado(estado);
        return tareaRepository.save(existente);
    }

    // "Ana Pérez (Especialista)" (nombre del usuario) comienza con "Ana Pérez" (campo especialista de la tarea)
    private boolean esTareaDe(Usuario usuario, Tarea tarea) {
        return usuario.getNombre().toLowerCase().startsWith(tarea.getEspecialista().toLowerCase());
    }

    private Usuario buscarUsuario(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Usuario no encontrado: " + username));
    }

    @Transactional(readOnly = true)
    public List<Tarea> listarTodas() {
        return tareaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Tarea obtenerPorId(Long id) {
        return tareaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tarea no encontrada con id: " + id));
    }

    public Tarea crear(TareaRequest req) {
        Proyecto proyecto = buscarProyectoPorCodigo(req.proyectoCodigo());
        Tarea tarea = new Tarea(
                req.especialista().trim(),
                req.tarea().trim(),
                proyecto,
                req.estado().trim(),
                req.prioridad().trim(),
                req.horas()
        );
        return tareaRepository.save(tarea);
    }

    public Tarea actualizar(Long id, TareaRequest req) {
        Tarea existente = obtenerPorId(id);
        Proyecto proyecto = buscarProyectoPorCodigo(req.proyectoCodigo());

        existente.setEspecialista(req.especialista().trim());
        existente.setTarea(req.tarea().trim());
        existente.setProyecto(proyecto);
        existente.setEstado(req.estado().trim());
        existente.setPrioridad(req.prioridad().trim());
        existente.setHoras(req.horas());

        return tareaRepository.save(existente);
    }

    // Permite cambiar rápidamente el estado de una tarea (ej. desde el botón "Iniciar" en VistaEspecialista)
    public Tarea actualizarEstado(Long id, String nuevoEstado) {
        Tarea existente = obtenerPorId(id);
        existente.setEstado(nuevoEstado.trim());
        return tareaRepository.save(existente);
    }

    public void eliminar(Long id) {
        Tarea existente = obtenerPorId(id);
        tareaRepository.delete(existente);
    }

    private Proyecto buscarProyectoPorCodigo(String codigo) {
        String codigoNormalizado = codigo.trim().toUpperCase();
        return proyectoRepository.findByCodigo(codigoNormalizado)
                .orElseThrow(() -> new IllegalArgumentException("Proyecto no encontrado con código: " + codigoNormalizado));
    }
}