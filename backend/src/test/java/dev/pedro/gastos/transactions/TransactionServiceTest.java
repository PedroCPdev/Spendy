package dev.pedro.gastos.transactions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.categories.Category;
import dev.pedro.gastos.categories.CategoryService;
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
    private final CategoryService categories = Mockito.mock(CategoryService.class);
    private final TransactionService service = new TransactionService(repository, categories);
    private final UUID userId = UUID.randomUUID();
    private final Category comida = new Category(null, TransactionType.EXPENSE, "Comida", "#f97316");
    private final Category freelance = new Category(null, TransactionType.INCOME, "Freelance", "#10b981");

    private TransactionRequest expense(Category category) {
        return new TransactionRequest(
                TransactionType.EXPENSE,
                category.getId(),
                " Mercado ",
                new BigDecimal("120.50"),
                LocalDate.of(2026, 12, 10));
    }

    @Test
    @DisplayName("TRX-01: salva gasto do usuário com descrição sem espaços")
    void trx01_salvaGasto() {
        when(categories.visible(userId, comida.getId())).thenReturn(comida);
        when(repository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var saved = service.create(userId, expense(comida));

        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getDescription()).isEqualTo("Mercado");
        assertThat(saved.getCategory()).isSameAs(comida);
    }

    @Test
    @DisplayName("TRX-03: rejeita categoria de entrada num gasto")
    void trx03_rejeitaCategoriaDeOutroTipo() {
        when(categories.visible(userId, freelance.getId())).thenReturn(freelance);

        assertThatThrownBy(() -> service.create(userId, expense(freelance)))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("categoryId");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("CAT-04: categoria de outro usuário não pode ser usada")
    void cat04_naoUsaCategoriaAlheia() {
        var alheia = new Category(UUID.randomUUID(), TransactionType.EXPENSE, "Pet", "#ff0000");
        when(categories.visible(userId, alheia.getId()))
                .thenThrow(new FieldValidationException("categoryId", "Categoria inválida"));

        assertThatThrownBy(() -> service.create(userId, expense(alheia))).isInstanceOf(FieldValidationException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("TRX-04: lista pelo intervalo do mês inteiro")
    void trx04_listaPeloIntervaloDoMes() {
        var tx = new Transaction(
                userId, TransactionType.EXPENSE, comida, "Cinema", BigDecimal.TEN, LocalDate.of(2026, 2, 14));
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

    private Transaction existing() {
        var tx = new Transaction(
                userId, TransactionType.EXPENSE, comida, "Mercado", BigDecimal.TEN, LocalDate.of(2026, 12, 1));
        when(repository.findByIdAndUserId(tx.getId(), userId)).thenReturn(Optional.of(tx));
        return tx;
    }

    @Test
    @DisplayName("TRX-08: edita descrição, valor, data e categoria do lançamento")
    void trx08_editaLancamento() {
        var tx = existing();
        var transporte = new Category(null, TransactionType.EXPENSE, "Transporte", "#0ea5e9");
        when(categories.visible(userId, transporte.getId())).thenReturn(transporte);
        when(repository.save(tx)).thenReturn(tx);

        var updated = service.update(userId, tx.getId(), expense(transporte));

        assertThat(updated.getDescription()).isEqualTo("Mercado");
        assertThat(updated.getAmount()).isEqualByComparingTo("120.50");
        assertThat(updated.getOccurredOn()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(updated.getCategory()).isSameAs(transporte);
        assertThat(updated.getType()).isEqualTo(TransactionType.EXPENSE);
    }

    @Test
    @DisplayName("TRX-09: edição com categoria de outro tipo é rejeitada e nada muda")
    void trx09_rejeitaCategoriaDeOutroTipo() {
        var tx = existing();
        when(categories.visible(userId, freelance.getId())).thenReturn(freelance);

        assertThatThrownBy(() -> service.update(userId, tx.getId(), expense(freelance)))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("categoryId");
        assertThat(tx.getCategory()).isSameAs(comida);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("TRX-10: editar lançamento de outro usuário responde não encontrado")
    void trx10_naoEditaLancamentoAlheio() {
        var id = UUID.randomUUID();
        when(repository.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(userId, id, expense(comida))).isInstanceOf(NotFoundException.class);
        verify(repository, never()).save(any());
    }
}
