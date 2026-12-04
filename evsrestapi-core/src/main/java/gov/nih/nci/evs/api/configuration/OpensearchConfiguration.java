package gov.nih.nci.evs.api.configuration;

// import static org.mockito.Mockito.timeout;

import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.http.config.Http1Config;
import org.apache.hc.core5.util.Timeout;
import org.opensearch.client.RestClient;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.data.core.OpenSearchOperations;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Configuration for opensearch. */
@Configuration
public class OpensearchConfiguration {

  /** the logger *. */
  private static final Logger logger = LoggerFactory.getLogger(OpensearchConfiguration.class);

  /** the environment with properties *. */
  @Autowired Environment env;

  /**
   * Client.
   *
   * @return the rest high level client
   */
  @Bean
  RestHighLevelClient client() {
    final String osHost = env.getProperty("nci.evs.opensearch.server.host");
    if (osHost == null) {
      throw new IllegalStateException("nci.evs.opensearch.server.host property is required");
    }
    final String osPortStr = env.getProperty("nci.evs.opensearch.server.port");
    if (osPortStr == null) {
      throw new IllegalStateException("nci.evs.opensearch.server.port property is required");
    }
    final int osPort = Integer.parseInt(osPortStr);
    final String osScheme = env.getProperty("nci.evs.opensearch.server.scheme");
    if (osScheme == null) {
      throw new IllegalStateException("nci.evs.opensearch.server.scheme property is required");
    }
    final String timeoutStr = env.getProperty("nci.evs.opensearch.timeout");
    if (timeoutStr == null) {
      throw new IllegalStateException("nci.evs.opensearch.timeout property is required");
    }
    final int timeout = Integer.parseInt(timeoutStr);
    final int maxResponseHeaderCount =
        env.getProperty("nci.evs.opensearch.max-response-header-count", Integer.class, 4096);
    if (maxResponseHeaderCount < 1) {
      throw new IllegalArgumentException(
          "nci.evs.opensearch.max-response-header-count must be positive");
    }
    logger.info(
        String.format("Configuring opensearch client for host %s %s %s", osHost, osPort, timeout));
    return new RestHighLevelClient(
        RestClient.builder(new HttpHost(osScheme, osHost, osPort))
            .setRequestConfigCallback(
                builder ->
                    builder
                        .setConnectTimeout(Timeout.ofMilliseconds(timeout))
                        .setResponseTimeout(Timeout.ofMilliseconds(timeout)))
            // This hooks the HTTP layer, after Spring Data has serialized Query objects into
            // replayable OpenSearch REST requests.
            .setHttpClientConfigCallback(
                builder ->
                    builder
                        // Delete-by-query can return a task-resource header for each scroll batch.
                        .setHttp1Config(
                            Http1Config.custom().setMaxHeaderCount(maxResponseHeaderCount).build())
                        // OpenSearch 1.x rejects the newer cluster_manager_timeout parameter.
                        .addRequestInterceptorFirst(new OpenSearchLegacyCompatibilityInterceptor())
                        .addRequestInterceptorLast(new EvsOpenSearchRequestLoggingInterceptor())));

    // Alternate:
    // ClientConfiguration clientConfiguration =
    // ClientConfiguration.builder().connectedTo(esHost)..build();
    // return RestClients.create(clientConfiguration).rest();
  }

  /**
   * Open search operations. This is needed in order to inject an OpenSearchOperations into the
   * right place.
   *
   * @return the open search operations
   */
  @SuppressWarnings("resource")
  @Bean
  public OpenSearchOperations openSearchOperations() {
    return new EvsOpenSearchRestTemplate(client());
  }
}
