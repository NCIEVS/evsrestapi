package gov.nih.nci.evs.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gov.nih.nci.evs.api.util.ThreadLocalMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Input validation for standalone HasRole: discriminator, role, target, fields and error details.
 */
public class SearchControllerHasRoleInputValidationTests
    extends AbstractSearchControllerQueryTests {

  private static final String SEARCHED_TERMINOLOGY = "ncit";
  private static final String ROLE_CODE = "R101";
  private static final String ROLE_NAME = "Disease_Has_Primary_Anatomic_Site";
  private static final String ROLE_NAME_IN_WRONG_CASE = "disease_has_primary_anatomic_site";
  private static final String ASSOCIATION_CODE = "A8";
  private static final String UNKNOWN_ROLE_CODE = "R999";
  private static final int FIRST_RECORD = 0;
  private static final int SMALL_PAGE_SIZE = 10;

  @Test
  public void testHasRoleWithKnownRoleCodeReturnsOk() throws Exception {
    postQuery(getHasRoleQuery(ROLE_CODE, "C12971")).andExpect(status().isOk());
  }

  @Test
  public void testHasRoleWithKnownRoleNameReturnsOk() throws Exception {
    postQuery(getHasRoleQuery(ROLE_NAME, "C12971")).andExpect(status().isOk());
  }

  @Test
  public void testHasRoleWithEmptyRoleReturnsBadRequest() throws Exception {
    postQuery(getHasRoleQuery("", "C12971")).andExpect(status().isBadRequest());
  }

  @ParameterizedTest
  @ValueSource(strings = {"   ", "\t", "\n", "\u2003"})
  public void testHasRoleWithWhitespaceRoleReturnsBadRequest(final String role) throws Exception {
    postQuery(getHasRoleQuery(role, "C12971")).andExpect(status().isBadRequest());
  }

  @Test
  public void testHasRoleWithLowercaseRoleCodeReturnsBadRequest() throws Exception {
    postQuery(getHasRoleQuery("r101", "C12971")).andExpect(status().isBadRequest());
  }

  @Test
  public void testHasRoleWithTargetNameReturnsOk() throws Exception {
    postQuery(getHasRoleQuery(ROLE_CODE, "breast")).andExpect(status().isOk());
  }

  @Test
  public void testHasRoleWithNonexistentTargetReturnsOk() throws Exception {
    postQuery(getHasRoleQuery(ROLE_CODE, "C9999999")).andExpect(status().isOk());
  }

  @Test
  public void testHasRoleWithNullTypeReturnsBadRequest() throws Exception {
    postQuery("{\"type\":null,\"role\":\"R101\"}").andExpect(status().isBadRequest());
  }

  @Test
  public void testHasRoleWithUnknownTypeReturnsBadRequest() throws Exception {
    postQuery("{\"type\":\"UnknownHasRoleType\",\"role\":\"R101\"}")
        .andExpect(status().isBadRequest());
  }

  @Test
  public void testHasRoleWithRoleObjectReturnsBadRequest() throws Exception {
    postQuery("{\"type\":\"HasRole\",\"role\":{},\"target\":\"C12971\"}")
        .andExpect(status().isBadRequest());
  }

  @Test
  public void testHasRoleWithRoleArrayReturnsBadRequest() throws Exception {
    postQuery("{\"type\":\"HasRole\",\"role\":[],\"target\":\"C12971\"}")
        .andExpect(status().isBadRequest());
  }

  @Test
  public void testHasRoleWithTargetArrayReturnsBadRequest() throws Exception {
    postQuery("{\"type\":\"HasRole\",\"target\":[],\"role\":\"R101\"}")
        .andExpect(status().isBadRequest());
  }

  @Test
  public void testHasRoleWithoutTargetReturnsOk() throws Exception {
    postQuery("{\"type\":\"HasRole\",\"role\":\"R101\"}").andExpect(status().isOk());
  }

  @Test
  public void testHasRoleWithNullTargetReturnsOk() throws Exception {
    postQuery(getHasRoleQuery(ROLE_CODE, null)).andExpect(status().isOk());
  }

  @Test
  public void testHasRoleWithEmptyTargetReturnsOk() throws Exception {
    postQuery(getHasRoleQuery(ROLE_CODE, "")).andExpect(status().isOk());
  }

  @ParameterizedTest
  @ValueSource(strings = {"   ", "\t", "\n", "\u2003"})
  public void testHasRoleWithWhitespaceTargetReturnsOk(final String target) throws Exception {
    postQuery(getHasRoleQuery(ROLE_CODE, target)).andExpect(status().isOk());
  }

  /** Test HasRole with a role the terminology doesn't have is rejected as a bad request. */
  @Test
  public void testHasRoleWithUnknownRoleReturnsBadRequest() {
    final ResponseEntity<String> response = exchangeRoleQuery(UNKNOWN_ROLE_CODE);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  /**
   * Test HasRole with an unknown role gets an error naming it and listing the terminology's roles,
   * each code with its name.
   */
  @Test
  public void testHasRoleWithUnknownRoleErrorNamesRoleAndListsRoles() {
    final String message = getErrorMessage(exchangeRoleQuery(UNKNOWN_ROLE_CODE));

    assertThat(message).contains(UNKNOWN_ROLE_CODE).contains(ROLE_CODE + " (" + ROLE_NAME + ")");
  }

  /**
   * Test HasRole with a role name in the wrong case is rejected as a bad request: role names are
   * compared case-sensitively.
   */
  @Test
  public void testHasRoleWithRoleNameInWrongCaseReturnsBadRequest() {
    final ResponseEntity<String> response = exchangeRoleQuery(ROLE_NAME_IN_WRONG_CASE);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  /**
   * Test HasRole with an association code as the role is rejected as a bad request: associations
   * are searched with HasAssociation.
   */
  @Test
  public void testHasRoleWithAssociationCodeReturnsBadRequest() {
    final ResponseEntity<String> response = exchangeRoleQuery(ASSOCIATION_CODE);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  /**
   * Test HasRole without a type is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleWithoutTypeReturnsBadRequest() throws Exception {
    final String withoutTypeQuery =
        """
        {"role": "R101"}
        """;

    postQuery(withoutTypeQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasRole without a role is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleWithoutRoleReturnsBadRequest() throws Exception {
    final String withoutRoleQuery =
        """
        {"type": "HasRole", "target": "C12971"}
        """;

    postQuery(withoutRoleQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasRole with a null role is rejected as a bad request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleWithNullRoleReturnsBadRequest() throws Exception {
    final String nullRoleQuery =
        """
        {"type": "HasRole", "role": null, "target": "C12971"}
        """;

    postQuery(nullRoleQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasRole with the target given as a query instead of a name or code is rejected as a bad
   * request.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleWithTargetGivenAsQueryReturnsBadRequest() throws Exception {
    final String targetAsQueryQuery =
        """
        {"type": "HasRole", "role": "R101", "target": {"type": "Exact", "term": "C12971"}}
        """;

    postQuery(targetAsQueryQuery).andExpect(status().isBadRequest());
  }

  /**
   * Test HasRole with a field it doesn't have is rejected as a bad request, e.g. a role source.
   *
   * @throws Exception the exception
   */
  @Test
  public void testHasRoleWithUnknownFieldReturnsBadRequest() throws Exception {
    final String unknownFieldQuery =
        """
        {"type": "HasRole", "role": "R101", "source": "NCI"}
        """;

    postQuery(unknownFieldQuery).andExpect(status().isBadRequest());
  }

  /** A HasRole without a role gets an error naming the role field. */
  @Test
  public void testHasRoleWithoutRoleErrorNamesField() {
    final String withoutRoleQuery = "{\"type\": \"HasRole\", \"target\": \"C12971\"}";

    final String message =
        getErrorMessage(exchangeQuery(withoutRoleQuery, FIRST_RECORD, SMALL_PAGE_SIZE));

    assertThat(message).contains("role");
  }

  /** Reads an error over real HTTP so the application's error controller is exercised. */
  private ResponseEntity<String> exchangeRoleQuery(final String role) {
    return exchangeQuery(
        SEARCHED_TERMINOLOGY, getHasRoleQuery(role, null), FIRST_RECORD, SMALL_PAGE_SIZE);
  }

  /** Preserves explicit null values; omission cases use literal request bodies. */
  private static String getHasRoleQuery(final String role, final String target) {
    return ThreadLocalMapper.get()
        .createObjectNode()
        .put("type", "HasRole")
        .put("role", role)
        .put("target", target)
        .toString();
  }
}
