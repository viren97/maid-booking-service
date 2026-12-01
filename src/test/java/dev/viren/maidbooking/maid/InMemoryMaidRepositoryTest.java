package dev.viren.maidbooking.maid;

import static dev.viren.maidbooking.support.TestData.maid;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class InMemoryMaidRepositoryTest {

    private final InMemoryMaidRepository repository = new InMemoryMaidRepository();

    @Test
    void findByLocality_returnsOnlyMaidsInThatLocality_ignoringCaseAndSpaces() {
        repository.save(maid("a"));
        repository.save(maid("b", "indiranagar", 4.0, Gender.MALE, Set.of(), "250.00"));

        assertThat(repository.findByLocality(new Locality("  Koramangala ")))
                .extracting(Maid::id)
                .containsExactly("a");
    }

    @Test
    void findByLocality_unknownLocality_returnsEmpty() {
        repository.save(maid("a"));

        assertThat(repository.findByLocality(new Locality("whitefield"))).isEmpty();
    }

    @Test
    void findById_savedMaid_isReturned() {
        Maid saved = repository.save(maid("a"));

        assertThat(repository.findById("a")).contains(saved);
    }
}
