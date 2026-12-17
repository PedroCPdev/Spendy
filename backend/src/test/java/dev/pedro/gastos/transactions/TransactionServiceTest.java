package dev.pedro.gastos.transactions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.shared.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TransactionServiceTest {

    private final TransactionRepository repository = Mockito.mock(TransactionRepository.class);
    private final TransactionService service = new TransactionService(repository);
    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("TRX-01: salva gasto do usuário com descrição sem espaços")
    void trx01_salvaGasto() {
        when(repository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var saved = service.create(
                userId,
                new CreateTransactionRequest(
                        TransactionType.EXPENSE,
                        Category.COMIDA,
                        " Mercado ",
                        new BigDecimal("120.50"),
                        LocalDate.of(2026, 12, 10)));

        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getDescription()).isEqualTo("Mercado");
        assertThat(saved.getCategory()).isEqualTo(Category.COMIDA);
    }

    @Test
    @DisplayName("TRX-03: rejeita categoria de entrada num gasto")
    void trx03_rejeitaCategoriaDeOutroTipo() {
        var request = new CreateTransactionRequest(
                TransactionType.EXPENSE, Category.FREELANCE, "Erro", BigDecimal.TEN, LocalDate.now());

        assertThatThrownBy(() -> service.create(userId, request))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("category");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("TRX-04: lista pelo intervalo do mês inteiro")
    void trx04_listaPeloIntervaloDoMes() {
        var tx = new Transaction(
                userId, TransactionType.EXPENSE, Category.LAZER, "Cinema", BigDecimal.TEN, LocalDate.of(2026, 2, 14));
        when(repository.findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescCreatedAtDesc(
                        userId, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .thenReturn(List.of(tx));

        assertThat(service.list(userId, YearMonth.of(2026, 2))).containsExactly(tx);
    }

    @Test
    @DisplayName("TRX-04: mês sem lançamentos devolve lista vazia")
    void trx04_mesVazio() {
        assertThat(service.list(userId, YearMonth.of(2026, 3))).isEmpty();
        verify(repository)
                .findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescCreatedAtDesc(
                        userId, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));
    }

    @Test
    @DisplayName("AUTH-05: excluir lançamento de outro usuário responde não encontrado")
    void auth05_naoExcluiLancamentoAlheio() {
        var id = UUID.randomUUID();
        when(repository.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(userId, id)).isInstanceOf(NotFoundException.class);
        verify(repository, never()).delete(any());
    }
}
