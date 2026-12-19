package dev.pedro.gastos.savings;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.shared.NotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavingsService {

    private final SavingsBoxRepository boxes;
    private final SavingsMovementRepository movements;
    private final Clock clock;

    public SavingsService(SavingsBoxRepository boxes, SavingsMovementRepository movements, Clock clock) {
        this.boxes = boxes;
        this.movements = movements;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SavingsBox> boxes(UUID userId) {
        return boxes.findByUserIdOrderByCreatedAtAsc(userId);
    }

    /** Movimentos do usuário agrupados por caixinha, do mais recente ao mais antigo. */
    @Transactional(readOnly = true)
    public Map<UUID, List<SavingsMovement>> movementsByBox(UUID userId) {
        return movements.findByUserIdOrderByDateDescCreatedAtDesc(userId).stream()
                .collect(Collectors.groupingBy(SavingsMovement::getBoxId));
    }

    /** O mês de início é o mês atual em Brasília e não muda nas edições. */
    @Transactional
    public SavingsBox create(UUID userId, BoxRequest request) {
        var box = new SavingsBox(userId, YearMonth.now(clock));
        apply(box, request);
        return boxes.save(box);
    }

    @Transactional
    public SavingsBox update(UUID userId, UUID boxId, BoxRequest request) {
        var box = find(userId, boxId);
        apply(box, request);
        return boxes.save(box);
    }

    /** Excluir a caixinha apaga os movimentos dela: somem também do `saved` do resumo. */
    @Transactional
    public void delete(UUID userId, UUID boxId) {
        var box = find(userId, boxId);
        movements.deleteByBoxId(box.getId());
        boxes.delete(box);
    }

    @Transactional
    public SavingsMovement addMovement(UUID userId, UUID boxId, MovementRequest request) {
        var box = find(userId, boxId);
        return movements.save(
                new SavingsMovement(userId, box.getId(), request.type(), request.amount(), request.date()));
    }

    @Transactional
    public void deleteMovement(UUID userId, UUID id) {
        var movement = movements
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Movimento não encontrado"));
        movements.delete(movement);
    }

    /** Aportes menos resgates do mês em todas as caixinhas: o resumo desconta do saldo. */
    @Transactional(readOnly = true)
    public BigDecimal savedIn(UUID userId, YearMonth month) {
        return movements.netBetween(userId, month.atDay(1), month.atEndOfMonth());
    }

    /** Caixinha de outro usuário responde 404, igual a uma que não existe. */
    private SavingsBox find(UUID userId, UUID boxId) {
        return boxes.findByIdAndUserId(boxId, userId)
                .orElseThrow(() -> new NotFoundException("Caixinha não encontrada"));
    }

    private static void apply(SavingsBox box, BoxRequest request) {
        var option = parseOption(request.option());
        if (option == SavingsOption.CUSTOM && request.customRate() == null) {
            throw new FieldValidationException("customRate", "Informe a taxa ao ano");
        }
        box.update(request.name(), request.amount(), option, request.customRate());
    }

    private static SavingsOption parseOption(String raw) {
        return Arrays.stream(SavingsOption.values())
                .filter(o -> o.name().equals(raw))
                .findFirst()
                .orElseThrow(() -> new FieldValidationException("option", "Investimento desconhecido"));
    }
}
