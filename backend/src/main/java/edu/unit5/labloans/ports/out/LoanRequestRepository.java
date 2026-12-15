package edu.unit5.labloans.ports.out;

import java.util.List;
import java.util.Optional;

import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.RequestFilter;

/**
 * Implementado por ANDY con JPA/PostgreSQL. {@code save} debe persistir también las entradas
 * nuevas de {@code history} (tabla de historial) en la misma transacción.
 */
public interface LoanRequestRepository {

    /** Inserta si {@code id} es null; si no, actualiza. Devuelve la solicitud con su id. */
    LoanRequest save(LoanRequest request);

    Optional<LoanRequest> findById(long id);

    /** Todas las solicitudes de la unidad (el core filtra las que bloquean). */
    List<LoanRequest> findByUnitId(long unitId);

    /** Todas las solicitudes del solicitante (para evaluar vencidos). */
    List<LoanRequest> findByRequester(String requester);

    /** Búsqueda con criterios opcionales; equivalente a {@link RequestFilter#matches}. */
    List<LoanRequest> search(RequestFilter filter);
}
