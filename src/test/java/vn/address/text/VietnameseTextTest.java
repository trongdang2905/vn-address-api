package vn.address.text;

import static org.assertj.core.api.Assertions.assertThat;

import java.text.Normalizer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VietnameseTextTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Phường Đa Kao            | phuong da kao",
            "P. ĐA KAO                | phuong da kao",
            "p5                       | phuong 5",
            "P.05                     | phuong 5",
            "phường 05, q.03          | phuong 5 quan 3",
            "TP.HCM                   | thanh pho ho chi minh",
            "tphcm                    | thanh pho ho chi minh",
            "12/3 Nguyễn Trãi         | 12/3 nguyen trai",
            "007 Lê Lợi               | 007 le loi",
            "123 ng trai, p.5, q3, tphcm | 123 ng trai phuong 5 quan 3 thanh pho ho chi minh",
    })
    void normalizes(String input, String expected) {
        assertThat(VietnameseText.normalize(input)).isEqualTo(expected);
    }

    @Test
    void composedAndDecomposedUnicodeAreEqual() {
        String decomposed = Normalizer.normalize("Phường Bến Nghé", Normalizer.Form.NFD);
        assertThat(VietnameseText.normalize(decomposed)).isEqualTo("phuong ben nghe");
    }
}
