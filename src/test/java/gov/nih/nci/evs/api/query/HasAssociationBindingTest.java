package gov.nih.nci.evs.api.query;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gov.nih.nci.evs.api.configuration.JacksonConfiguration;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.http.MockHttpInputMessage;

/** Checks structured values against the production HTTP converter's String-field contract. */
@SuppressWarnings("removal")
class HasAssociationBindingTest {

  @Test
  void testAssociationObjectIsRejectedByStringBinding() {
    assertThatThrownBy(() -> readQuery("association", "{}"))
        .isInstanceOf(HttpMessageNotReadableException.class);
  }

  @Test
  void testAssociationArrayIsRejectedByStringBinding() {
    assertThatThrownBy(() -> readQuery("association", "[]"))
        .isInstanceOf(HttpMessageNotReadableException.class);
  }

  @Test
  void testTargetObjectIsRejectedByStringBinding() {
    assertThatThrownBy(() -> readQuery("target", "{}"))
        .isInstanceOf(HttpMessageNotReadableException.class);
  }

  @Test
  void testTargetArrayIsRejectedByStringBinding() {
    assertThatThrownBy(() -> readQuery("target", "[]"))
        .isInstanceOf(HttpMessageNotReadableException.class);
  }

  /** Uses the converter registered by production MVC configuration, without Spring services. */
  private static EvsQuery readQuery(final String field, final String value) throws Exception {
    final List<HttpMessageConverter<?>> converters = new ArrayList<>();
    new JacksonConfiguration().extendMessageConverters(converters);
    final MappingJackson2HttpMessageConverter converter =
        (MappingJackson2HttpMessageConverter) converters.getFirst();
    final String otherField =
        field.equals("association") ? "\"target\":\"C12971\"" : "\"association\":\"A7\"";
    final String json =
        "{\"type\":\"HasAssociation\",\"" + field + "\":" + value + "," + otherField + "}";
    final MockHttpInputMessage message =
        new MockHttpInputMessage(json.getBytes(StandardCharsets.UTF_8));
    message.getHeaders().setContentType(MediaType.APPLICATION_JSON);

    return (EvsQuery) converter.read(EvsQuery.class, message);
  }
}
