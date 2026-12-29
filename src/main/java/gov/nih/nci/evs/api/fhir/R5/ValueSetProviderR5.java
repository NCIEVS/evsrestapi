package gov.nih.nci.evs.api.fhir.R5;

import ca.uhn.fhir.model.api.annotation.Description;
import ca.uhn.fhir.rest.annotation.History;
import ca.uhn.fhir.rest.annotation.IdParam;
import ca.uhn.fhir.rest.annotation.Operation;
import ca.uhn.fhir.rest.annotation.OperationParam;
import ca.uhn.fhir.rest.annotation.OptionalParam;
import ca.uhn.fhir.rest.annotation.Read;
import ca.uhn.fhir.rest.annotation.Search;
import ca.uhn.fhir.rest.param.*;
import ca.uhn.fhir.rest.server.IResourceProvider;
import ca.uhn.fhir.rest.server.exceptions.InternalErrorException;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import ca.uhn.fhir.rest.server.servlet.ServletRequestDetails;
import gov.nih.nci.evs.api.fhir.FhirOperations;
import gov.nih.nci.evs.api.fhir.vcl.InvalidVclException;
import gov.nih.nci.evs.api.fhir.vcl.UnsupportedVclException;
import gov.nih.nci.evs.api.fhir.vcl.VclParser;
import gov.nih.nci.evs.api.fhir.vcl.VclUrl;
import gov.nih.nci.evs.api.model.Association;
import gov.nih.nci.evs.api.model.Concept;
import gov.nih.nci.evs.api.model.ConceptResultList;
import gov.nih.nci.evs.api.model.Definition;
import gov.nih.nci.evs.api.model.IncludeParam;
import gov.nih.nci.evs.api.model.Property;
import gov.nih.nci.evs.api.model.SearchCriteria;
import gov.nih.nci.evs.api.model.Synonym;
import gov.nih.nci.evs.api.model.Terminology;
import gov.nih.nci.evs.api.service.MetadataService;
import gov.nih.nci.evs.api.service.OpenSearchService;
import gov.nih.nci.evs.api.service.OpensearchQueryService;
import gov.nih.nci.evs.api.util.FHIRServerResponseException;
import gov.nih.nci.evs.api.util.FhirUtility;
import gov.nih.nci.evs.api.util.TerminologyUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hl7.fhir.r5.model.BooleanType;
import org.hl7.fhir.r5.model.Bundle;
import org.hl7.fhir.r5.model.CanonicalType;
import org.hl7.fhir.r5.model.CodeType;
import org.hl7.fhir.r5.model.Coding;
import org.hl7.fhir.r5.model.IdType;
import org.hl7.fhir.r5.model.IntegerType;
import org.hl7.fhir.r5.model.Meta;
import org.hl7.fhir.r5.model.OperationOutcome;
import org.hl7.fhir.r5.model.OperationOutcome.IssueType;
import org.hl7.fhir.r5.model.Parameters;
import org.hl7.fhir.r5.model.StringType;
import org.hl7.fhir.r5.model.UriType;
import org.hl7.fhir.r5.model.ValueSet;
import org.hl7.fhir.r5.model.ValueSet.ConceptPropertyComponent;
import org.hl7.fhir.r5.model.ValueSet.ConceptReferenceDesignationComponent;
import org.hl7.fhir.r5.model.ValueSet.ValueSetExpansionContainsComponent;
import org.hl7.fhir.r5.model.ValueSet.ValueSetExpansionParameterComponent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/** FHIR R5 ValueSet provider. */
@Component
public class ValueSetProviderR5 implements IResourceProvider {
  /** The logger. */
  private static Logger logger = LoggerFactory.getLogger(ValueSetProviderR5.class);

  /** The error for a VCL code system that isn't loaded. Doesn't list the loaded ones on purpose. */
  private static final String UNKNOWN_VCL_SYSTEM_MESSAGE =
      "system: '%s' isn't a code system of this server";

  /** The property whose {@code =} filter matches concepts that have the value as a child. */
  private static final String CHILD_PROPERTY = "child";

  /** The property whose {@code =} filter matches concepts that have the value as a parent. */
  private static final String PARENT_PROPERTY = "parent";

  /** The properties whose {@code =} filters match on the hierarchy, not stored properties. */
  private static final Set<String> RELATIVE_PROPERTIES = Set.of(CHILD_PROPERTY, PARENT_PROPERTY);

  /** The search service. */
  @Autowired OpenSearchService searchService;

  /** The search service. */
  @Autowired OpensearchQueryService osQueryService;

  /** The metadata service. */
  @Autowired MetadataService metadataService;

  /** The term utils. */
  /* The terminology utils */
  @Autowired TerminologyUtils termUtils;

  /**
   * Returns the type of resource for this provider.
   *
   * @return the resource
   */
  @Override
  public Class<ValueSet> getResourceType() {
    return ValueSet.class;
  }

  /**
   * Find value sets.
   *
   * <p>See https://hl7.org/fhir/R5/valueset.html (find "search parameters")
   *
   * @param request the request
   * @param id the id
   * @param date the date
   * @param code the code
   * @param name the name
   * @param title the title
   * @param url the url
   * @param version the version
   * @param count the count
   * @param offset the offset
   * @return the list
   * @throws Exception the exception
   */
  @Search
  public Bundle findValueSets(
      final HttpServletRequest request,
      @OptionalParam(name = "_id") final TokenParam id,
      @OptionalParam(name = "date") final DateRangeParam date,
      @OptionalParam(name = "code") final StringParam code,
      @OptionalParam(name = "name") final StringParam name,
      @OptionalParam(name = "title") final StringParam title,
      @OptionalParam(name = "url") final UriParam url,
      @OptionalParam(name = "version") final StringParam version,
      @Description(shortDefinition = "Number of entries to return") @OptionalParam(name = "_count")
          final NumberParam count,
      @Description(shortDefinition = "Start offset, used when reading a next page")
          @OptionalParam(name = "_offset")
          final NumberParam offset,
      @Description(shortDefinition = "Sort by field (name, title, publisher, date, url)")
          @OptionalParam(name = "_sort")
          final StringParam sort)
      throws Exception {
    FhirUtilityR5.notSupportedSearchParams(request);
    final List<Terminology> terms = termUtils.getIndexedTerminologies(osQueryService);
    final List<ValueSet> list = new ArrayList<>();
    final Map<String, Terminology> map = new HashMap<>();
    if (code == null) {
      for (final Terminology terminology : terms) {
        map.put(terminology.getTerminology(), terminology);
        final ValueSet vs = FhirUtilityR5.toR5VS(terminology);
        // Skip non-matching
        if (id != null && !id.getValue().equals(vs.getId())) {
          //   logger.debug("  SKIP id mismatch = " + vs.getId());
          continue;
        }
        if (date != null && !FhirUtility.compareDateRange(date, vs.getDate())) {
          //  logger.debug("  SKIP date mismatch = " + vs.getDate());
          continue;
        }
        if (url != null && !FhirUtility.compareUri(url, vs.getUrl())) {
          //   logger.debug("  SKIP url mismatch = " + vs.getUrl());
          continue;
        }
        if (title != null && !FhirUtility.compareString(title, vs.getTitle())) {
          // logger.debug("  SKIP title mismatch = " + vs.getTitle());
          continue;
        }
        if (name != null && !FhirUtility.compareString(name, vs.getName())) {
          // logger.debug("  SKIP name mismatch = " + vs.getName());
          continue;
        }
        if (version != null && !FhirUtility.compareString(version, vs.getVersion())) {
          //  logger.debug("  SKIP version mismatch = " + vs.getVersion());
          continue;
        }
        list.add(vs);
      }
    }
    final List<Concept> subsets = getNcitSubsets();
    final Set<Concept> subsetsAsConcepts =
        subsets.stream().flatMap(Concept::streamSelfAndChildren).collect(Collectors.toSet());

    for (final Concept subset : subsetsAsConcepts) {
      final ValueSet vs = FhirUtilityR5.toR5VS(map.get(subset.getTerminology()), subset);
      // Skip non-matching
      if (id != null && !id.getValue().equals(vs.getId())) {
        // logger.debug("  SKIP id mismatch = " + vs.getUrl());
        continue;
      }
      if (date != null && !FhirUtility.compareDateRange(date, vs.getDate())) {
        // logger.debug("  SKIP date mismatch = " + vs.getDate());
        continue;
      }
      if (url != null && !FhirUtility.compareUri(url, vs.getUrl())) {
        //  logger.debug("  SKIP url mismatch = " + vs.getUrl());
        continue;
      }
      if (title != null && !FhirUtility.compareString(title, vs.getTitle())) {
        //  logger.debug("  SKIP title mismatch = " + vs.getTitle());
        continue;
      }
      if (name != null && !FhirUtility.compareString(name, vs.getName())) {
        // logger.debug("  SKIP name mismatch = " + vs.getName());
        continue;
      }
      if (code != null
          && !vs.getIdentifier().stream().anyMatch(i -> i.getValue().equals(code.getValue()))) {
        //  logger.debug("  SKIP code mismatch = " + vs.getTitle());
        continue;
      }
      list.add(vs);
    }

    // Apply sorting if requested
    applySorting(list, sort);

    return FhirUtilityR5.makeBundle(request, list, count, offset);
  }

  /**
   * Gets the ncit subsets.
   *
   * @return the ncit subsets
   * @throws Exception the exception
   */
  @Cacheable("ncitsubsets")
  public List<Concept> getNcitSubsets() throws Exception {
    return metadataService.getSubsets("ncit", Optional.of("minimal"), Optional.empty());
  }

  /**
   * Gets the parameter value.
   *
   * @param param the param
   * @param request the request
   * @param paramName the param name
   * @return the parameter value
   */
  // Helper methods to extract parameters reliably
  private String getParameterValue(
      StringParam param, HttpServletRequest request, String paramName) {
    if (param != null && param.getValue() != null) {
      return param.getValue();
    }
    return request.getParameter(paramName);
  }

  /**
   * Gets the boolean parameter value.
   *
   * @param param the param
   * @param request the request
   * @param paramName the param name
   * @param defaultValue the default value
   * @return the boolean parameter value
   */
  private boolean getBooleanParameterValue(
      BooleanType param, HttpServletRequest request, String paramName, boolean defaultValue) {
    if (param != null && param.getValue() != null) {
      return param.getValue();
    }
    String requestValue = request.getParameter(paramName);
    return requestValue != null ? "true".equalsIgnoreCase(requestValue) : defaultValue;
  }

  /**
   * Gets the int parameter value.
   *
   * @param param the param
   * @param request the request
   * @param paramName the param name
   * @param defaultValue the default value
   * @return the int parameter value
   */
  private int getIntParameterValue(
      IntegerType param, HttpServletRequest request, String paramName, int defaultValue) {
    if (param != null && param.getValue() != null) {
      return param.getValue();
    }
    String requestValue = request.getParameter(paramName);
    return requestValue != null ? Integer.parseInt(requestValue) : defaultValue;
  }

  /**
   * Expand implicit.
   *
   * <p>See https://hl7.org/fhir/R5/valueset-operation-expand.html
   *
   * @param request the request
   * @param details the details
   * @param valueSet the value set
   * @param url a canonical reference to the value set.
   * @param version the identifier used to identify the specific version of the value set to be used
   *     to generate expansion.
   * @param filter the text filter applied to the restrict codes that are returned.
   * @param offset the offset for the records.
   * @param count the count for how many codes should be returned in partial page view.
   * @param includeDesignations the include designations
   * @param includeDefinition the include definition
   * @param activeOnly controls whether the inactive concepts are include/excluded in the expansion.
   * @param properties the properties
   * @return the value set
   * @throws Exception the exception
   */
  @Operation(name = FhirOperations.OPERATION_EXPAND, idempotent = true)
  @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
  public ValueSet expandImplicit(
      final HttpServletRequest request,
      final ServletRequestDetails details,
      @OperationParam(name = "valueSet") final ValueSet valueSet,
      // @ResourceParam final ValueSet valueSet,
      @OperationParam(name = "url") final UriType url,
      @OperationParam(name = "valueSetVersion") final StringType version,
      // @OperationParam(name = "context") final UriType context,
      // @OperationParam(name = "contextDirection") final CodeType contextDirection,
      @OperationParam(name = "filter") final StringParam filter,
      // @OperationParam(name = "date") final DateTimeType date,
      @OperationParam(name = "offset") final IntegerType offset,
      @OperationParam(name = "count") final IntegerType count,
      @OperationParam(name = "includeDesignations") final BooleanType includeDesignations,
      // @OperationParam(name = "designation") final StringType designation,
      @OperationParam(name = "includeDefinition") final BooleanType includeDefinition,
      @OperationParam(name = "activeOnly") final BooleanType activeOnly,
      // @OperationParam(name = "excludeNested") final BooleanType excludeNested,
      // @OperationParam(name = "excludeNotForUI") final BooleanType excludeNotForUI,
      // @OperationParam(name = "excludePostCoordinated") final BooleanType
      // excludePostCoordinated,
      // @OperationParam(name = "displayLanguage") final StringType displayLanguage,
      // @OperationParam(name = "exclude-system") final StringType exclude_system,
      // @OperationParam(name = "system-version") final StringType system_version,
      // @OperationParam(name = "check-system-version") final StringType check_system_version,
      // @OperationParam(name = "force-system-version") final StringType force_system_version,
      @OperationParam(name = "property") final List<StringType> properties,
      @OperationParam(name = "_sort") final StringType sort)
      throws Exception {
    // Extract actual values - use @OperationParam if available, fallback to manual extraction
    String filterValue = getParameterValue(filter, request, "filter");
    boolean activeOnlyValue = getBooleanParameterValue(activeOnly, request, "activeOnly", false);
    boolean includeDesignationsValue =
        getBooleanParameterValue(includeDesignations, request, "includeDesignations", false);
    boolean includeDefinitionValue =
        getBooleanParameterValue(includeDefinition, request, "includeDefinition", false);
    int countValue = getIntParameterValue(count, request, "count", 1000);
    int offsetValue = getIntParameterValue(offset, request, "offset", 0);

    FhirUtilityR5.mutuallyExclusive("url", url, "valueSet", valueSet);

    if (valueSet != null) {
      return expandValueSet(
          request,
          valueSet,
          version,
          filterValue,
          count, // Pass original nullable parameter
          offset, // Pass original nullable parameter
          countValue,
          offsetValue,
          includeDesignations, // Pass original nullable parameter
          includeDefinition, // Pass original nullable parameter
          activeOnly, // Pass original nullable parameter
          includeDesignationsValue,
          includeDefinitionValue,
          activeOnlyValue);
    }

    // A VCL implicit value set URL is expanded as a compose, for GET and POST alike. Other urls
    // keep
    // the behavior below, including the 405 for POST.
    final boolean isVclRequest = url != null && VclUrl.getIsVcl(url.getValue());
    if (isVclRequest) {
      return expandValueSet(
          request,
          fetchVclValueSet(url.getValue()),
          version,
          filterValue,
          count,
          offset,
          countValue,
          offsetValue,
          includeDesignations,
          includeDefinition,
          activeOnly,
          includeDesignationsValue,
          includeDefinitionValue,
          activeOnlyValue);
    }

    // check if request is a post, throw exception as we don't support post
    // calls
    if (request.getMethod().equals("POST")) {
      throw FhirUtilityR5.exception(
          "POST method not supported for " + FhirOperations.OPERATION_EXPAND,
          IssueType.NOTSUPPORTED,
          405);
    }
    try {
      FhirUtilityR5.required("url", url);
      for (final String param :
          new String[] {
            "valueSet",
            "context",
            "contextDirection",
            "date",
            "designation",
            "excludeNested",
            "excludeNotForUI",
            "excludePostCoordinated",
            "displayLanguage",
            "exclude-system",
            "system-version",
            "check-system-version",
            "force-system-version",
            "_count",
            "_offset"
          }) {
        FhirUtilityR5.notSupported(request, param);
      }

      final List<ValueSet> vsList = findPossibleValueSets(null, null, url, version);
      if (vsList.isEmpty()) {
        throw FhirUtilityR5.exception(
            "Value set " + url.asStringValue() + " not found", IssueType.EXCEPTION, 500);
      }

      // Convert list of StringType properties to list of String property names
      // if provided
      List<String> propertyNames = null;
      if (properties != null && !properties.isEmpty()) {
        propertyNames = properties.stream().map(StringType::getValue).collect(Collectors.toList());
      }
      // If properties are indicated, retrieve the concept with all potentially
      // needed info
      IncludeParam includeParam = new IncludeParam("minimal");
      List<String> includeList = new ArrayList<>();
      if (propertyNames != null && !propertyNames.isEmpty()) {

        includeList.add("properties");
      }
      if (includeDefinition != null && includeDefinition.getValue().booleanValue() == true) {
        includeList.add("definitions");
      }
      if (includeDesignations != null && includeDesignations.getValue().booleanValue() == true) {
        includeList.add("synonyms");
      }
      if (includeList.size() >= 1) {
        includeList.add("parents");
        includeList.add("children");
      } else {
        includeList.add("minimal");
      }
      includeParam = new IncludeParam(String.join(",", includeList));

      final ValueSet vs = vsList.get(0);
      List<Concept> subsetMembers = new ArrayList<Concept>();
      final ValueSet.ValueSetExpansionComponent vsExpansion =
          new ValueSet.ValueSetExpansionComponent();
      if (url.getValue().contains("?fhir_vs=")) {
        Optional<Concept> conceptOpt =
            osQueryService.getConcept(
                vs.getIdentifier().get(0).getValue(),
                termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true),
                new IncludeParam("inverseAssociations"));
        if (!conceptOpt.isPresent()) {
          logger.warn("Referenced concept not found: {}", vs.getIdentifier().get(0).getValue());
          throw FhirUtilityR5.exception(
              "Referenced concept not found: " + vs.getIdentifier().get(0).getValue(),
              IssueType.EXCEPTION,
              500);
        }
        final List<Association> invAssoc = conceptOpt.get().getInverseAssociations();
        // Batch fetch all members in a single query instead of one getConcept call per
        // member (was O(n) round trips for an n-member subset).
        final List<String> relatedCodes =
            invAssoc.stream().map(Association::getRelatedCode).collect(Collectors.toList());
        if (!relatedCodes.isEmpty()) {
          subsetMembers.addAll(
              osQueryService.getConcepts(
                  relatedCodes,
                  termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true),
                  includeParam));
        }
        vsExpansion.setTotal(subsetMembers.size());
      } else {
        final List<Terminology> terminologies = new ArrayList<>();
        terminologies.add(termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true));
        final SearchCriteria sc = new SearchCriteria();
        sc.setPageSize(count != null ? count.getValue() : 10);
        sc.setFromRecord(offset != null ? offset.getValue() : 0);
        sc.setTerm(filter != null ? filter.getValue() : null);
        sc.setType("contains");

        // Handle sorting if provided
        if (sort != null && !sort.getValue().isEmpty()) {
          String sortValue = sort.getValue();
          boolean ascending = true;

          if (sortValue.startsWith("-")) {
            ascending = false;
            sortValue = sortValue.substring(1);
          }

          // Validate supported sort fields
          if (!java.util.Arrays.asList("code", "display").contains(sortValue)) {
            throw FhirUtilityR5.exception(
                "Unsupported sort field: " + sortValue + ". Supported fields: code, display",
                IssueType.NOTSUPPORTED,
                400);
          }

          // Map FHIR sort fields to Elasticsearch field names
          String elasticSortField = sortValue;
          if ("display".equals(sortValue)) {
            elasticSortField = "normName"; // Map display to normalized name field for sorting
          } else if ("code".equals(sortValue)) {
            elasticSortField = "code"; // Code field can be sorted as-is
          }

          sc.setSort(elasticSortField);
          sc.setAscending(ascending);
        }

        sc.setTerminology(
            terminologies.stream().map(Terminology::getTerminology).collect(Collectors.toList()));
        // Add property names to search criteria if indicated
        if (includeList.size() > 1) {
          sc.setInclude(String.join(",", includeList));
        }
        ConceptResultList subsetMembersList = searchService.findConcepts(terminologies, sc);
        subsetMembers = subsetMembersList.getConcepts();
        vsExpansion.setTotal(Math.toIntExact(subsetMembersList.getTotal()));
      }

      ValueSetExpansionParameterComponent vsParameter;
      vsExpansion.setTimestamp(new Date());
      vsExpansion.setOffset(offset != null ? offset.getValue() : 0);
      if (!subsetMembers.isEmpty()) {
        for (final Concept member : subsetMembers) {
          if (activeOnly != null && activeOnly.getValue() && !member.getActive()) {
            continue;
          }
          final ValueSetExpansionContainsComponent vsContains =
              new ValueSetExpansionContainsComponent();
          vsContains.setSystem(vs.getUrl());
          vsContains.setCode(member.getCode());
          vsContains.setDisplay(member.getName());

          // Add properties to the contains component if they were requested
          if (propertyNames != null && !propertyNames.isEmpty()) {
            // Check if '*' is specified to return all properties
            if (propertyNames.contains("*")) {
              List<String> allProps = getAllPropertyNames(member);
              for (String propertyName : allProps) {
                addConceptProperty(vsContains, member, propertyName);
              }
            } else {
              for (String propertyName : propertyNames) {
                addConceptProperty(vsContains, member, propertyName);
              }
            }
          }
          // Add definitions to the contains component if they were requested
          if (includeDefinition != null
              && includeDefinition.booleanValue()
              && member.getDefinitions() != null) {
            addConceptProperty(vsContains, member, "definition");
          }
          // Add synonyms to the contains component if they were requested
          if (includeDesignations != null
              && includeDesignations.booleanValue()
              && member.getSynonyms() != null) {
            for (Synonym term : member.getSynonyms()) {
              ConceptReferenceDesignationComponent designation =
                  new ConceptReferenceDesignationComponent()
                      .setLanguage("en")
                      .setUse(new Coding(term.getUri(), term.getTermType(), term.getName()))
                      .setValue(term.getName());

              vsContains.addDesignation(designation);
            }
          }
          vsExpansion.addContains(vsContains);
        }

        if (filter != null) {
          vsParameter = new ValueSetExpansionParameterComponent();
          vsParameter.setName("filter");
          vsParameter.setValue(new StringType(filter.getValue()));
          vsExpansion.addParameter(vsParameter);
        }

        if (count != null) {
          vsParameter = new ValueSetExpansionParameterComponent();
          vsParameter.setName("count");
          vsParameter.setValue(count);
          vsExpansion.addParameter(vsParameter);
        }

        if (offset != null) {
          vsParameter = new ValueSetExpansionParameterComponent();
          vsParameter.setName("offset");
          vsParameter.setValue(offset);
          vsExpansion.addParameter(vsParameter);
        }

        if (includeDefinition != null) {
          vsParameter = new ValueSetExpansionParameterComponent();
          vsParameter.setName("includeDefinition");
          vsParameter.setValue(includeDefinition);
          vsExpansion.addParameter(vsParameter);
        }

        if (includeDesignations != null) {
          vsParameter = new ValueSetExpansionParameterComponent();
          vsParameter.setName("includeDesignations");
          vsParameter.setValue(includeDesignations);
          vsExpansion.addParameter(vsParameter);
        }

        if (activeOnly != null) {
          vsParameter = new ValueSetExpansionParameterComponent();
          vsParameter.setName("activeOnly");
          vsParameter.setValue(activeOnly);
          vsExpansion.addParameter(vsParameter);
        }

        if (propertyNames != null && !propertyNames.isEmpty()) {
          for (String propertyName : propertyNames) {

            vsParameter = new ValueSetExpansionParameterComponent();
            vsParameter.setName("property");
            vsParameter.setValue(new StringType(propertyName));
            vsExpansion.addParameter(vsParameter);
          }
        }
      }
      vs.setExpansion(vsExpansion);
      return vs;
    } catch (final FHIRServerResponseException e) {
      throw e;
    } catch (final Exception e) {
      logger.error("Error occurred: ", e);
      throw FhirUtilityR5.exception("Failed to load value set", IssueType.EXCEPTION, 500);
    }
  }

  /**
   * Returns the value set a VCL implicit value set URL stands for: its expression parsed and
   * converted to a compose, with each code system checked against the loaded terminologies. A code
   * system written without a version gets the newest loaded version.
   *
   * @param vclUrl the VCL URL, e.g. {@code http://fhir.org/VCL?v1=(uri)concept%3C%3CC3224}
   * @return the value set, with its url set to the VCL URL
   * @throws Exception if the URL or expression is invalid or unsupported (HTTP 400), or a code
   *     system isn't loaded (HTTP 400)
   */
  private ValueSet fetchVclValueSet(final String vclUrl) throws Exception {
    final ValueSet valueSet = getVclValueSet(vclUrl);
    final List<Terminology> terminologies = termUtils.getIndexedTerminologies(osQueryService);
    for (final ValueSet.ConceptSetComponent conceptSet : valueSet.getCompose().getInclude()) {
      setVclSystemVersion(conceptSet, terminologies);
    }
    for (final ValueSet.ConceptSetComponent conceptSet : valueSet.getCompose().getExclude()) {
      setVclSystemVersion(conceptSet, terminologies);
    }

    return valueSet;
  }

  /**
   * Returns the value set a VCL URL's expression converts to, mapping VCL errors to HTTP 400.
   *
   * @param vclUrl the VCL URL
   * @return the value set, with its url set to the VCL URL
   */
  private static ValueSet getVclValueSet(final String vclUrl) {
    try {
      final ValueSet valueSet =
          VclComposeConverterR5.getValueSet(VclParser.parse(VclUrl.getExpression(vclUrl)));
      valueSet.setUrl(vclUrl);
      return valueSet;
    } catch (final UnsupportedVclException e) {
      throw FhirUtilityR5.exception(e.getMessage(), IssueType.NOTSUPPORTED, 400);
    } catch (final InvalidVclException e) {
      throw FhirUtilityR5.exception(e.getMessage(), IssueType.INVALID, 400);
    }
  }

  /**
   * Checks that a VCL include or exclude names a loaded code system, and gives it the newest loaded
   * version when none was written. Versions are compared as strings, as the version filters do.
   *
   * @param conceptSet the include or exclude
   * @param terminologies the loaded terminologies
   */
  private static void setVclSystemVersion(
      final ValueSet.ConceptSetComponent conceptSet, final List<Terminology> terminologies) {
    final List<String> loadedVersions =
        terminologies.stream()
            .filter(term -> conceptSet.getSystem().equals(term.getMetadata().getFhirUri()))
            .map(Terminology::getVersion)
            .filter(Objects::nonNull)
            .sorted(Comparator.reverseOrder())
            .toList();
    final boolean isLoadedSystem = !loadedVersions.isEmpty();
    if (!isLoadedSystem) {
      throw FhirUtilityR5.exception(
          UNKNOWN_VCL_SYSTEM_MESSAGE.formatted(conceptSet.getSystem()), IssueType.NOTFOUND, 400);
    }

    if (!conceptSet.hasVersion()) {
      conceptSet.setVersion(loadedVersions.getFirst());
    }
  }

  /**
   * Expand instance.
   *
   * <p>See https://hl7.org/fhir/R5/valueset-operation-expand.html
   *
   * @param request the request
   * @param details the details
   * @param id the id
   * @param url a canonical reference to the value set.
   * @param version the identifier used to identify the specific version of the value set to be used
   *     to generate expansion.
   * @param filter the text filter applied to the restrict codes that are returned.
   * @param offset the offset for the records.
   * @param count the count for how many codes should be returned in partial page view.
   * @param includeDesignations the include designations
   * @param includeDefinition the include definition
   * @param activeOnly controls whether the inactive concepts are include/excluded in the expansion.
   * @param properties the properties
   * @return the value set
   * @throws Exception the exception
   */
  @Operation(name = FhirOperations.OPERATION_EXPAND, idempotent = true)
  public ValueSet expandInstance(
      final HttpServletRequest request,
      final ServletRequestDetails details,
      @IdParam final IdType id,
      @OperationParam(name = "url") final UriType url,
      // @OperationParam(name = "valueSet") final ValueSet valueSet,
      @OperationParam(name = "valueSetVersion") final StringType version,
      // @OperationParam(name = "context") final UriType context,
      // @OperationParam(name = "contextDirection") final CodeType contextDirection,
      @OperationParam(name = "filter") final StringType filter,
      // @OperationParam(name = "date") final DateTimeType date,
      @OperationParam(name = "offset") final IntegerType offset,
      @OperationParam(name = "count") final IntegerType count,
      @OperationParam(name = "includeDesignations") final BooleanType includeDesignations,
      // @OperationParam(name = "designation") final StringType designation,
      @OperationParam(name = "includeDefinition") final BooleanType includeDefinition,
      @OperationParam(name = "activeOnly") final BooleanType activeOnly,
      // @OperationParam(name = "excludeNested") final BooleanType excludeNested,
      // @OperationParam(name = "excludeNotForUI") final BooleanType excludeNotForUI,
      // @OperationParam(name = "excludePostCoordinated") final BooleanType
      // excludePostCoordinated,
      // @OperationParam(name = "displayLanguage") final StringType displayLanguage,
      // @OperationParam(name = "exclude-system") final StringType exclude_system,
      // @OperationParam(name = "system-version") final StringType system_version,
      // @OperationParam(name = "check-system-version") final StringType check_system_version,
      // @OperationParam(name = "force-system-version") final StringType force_system_version,
      @OperationParam(name = "property") final List<StringType> properties,
      @OperationParam(name = "_sort") final StringType sort)
      throws Exception {
    // check if request is a post, throw exception as we don't support post
    // calls
    if (request.getMethod().equals("POST")) {
      throw FhirUtilityR5.exception(
          "POST method not supported for " + FhirOperations.OPERATION_EXPAND,
          IssueType.NOTSUPPORTED,
          405);
    }

    for (final String param :
        new String[] {
          "valueSet",
          "context",
          "contextDirection",
          "date",
          "designation",
          "excludeNested",
          "excludeNotForUI",
          "excludePostCoordinated",
          "displayLanguage",
          "exclude_system",
          "system_version",
          "check_system_version",
          "force_system_version",
          "_count",
          "_offset"
        }) {
      FhirUtilityR5.notSupported(request, param);
    }
    if (Collections.list(request.getParameterNames()).stream()
            .filter(k -> k.startsWith("_has"))
            .count()
        > 0) {
      FhirUtilityR5.notSupported(request, "_has");
    }

    try {

      final List<ValueSet> vsList = findPossibleValueSets(id, null, null, version);
      if (vsList.isEmpty()) {
        throw FhirUtilityR5.exception("Value set " + id + " not found", IssueType.EXCEPTION, 500);
      }

      // Convert list of StringType properties to list of String property names
      // if provided
      List<String> propertyNames = null;
      if (properties != null && !properties.isEmpty()) {
        propertyNames = properties.stream().map(StringType::getValue).collect(Collectors.toList());
      }
      // If properties are indicated, retrieve the concept with all potentially
      // needed info
      IncludeParam includeParam = new IncludeParam("minimal");
      List<String> includeList = new ArrayList<>();
      if (propertyNames != null && !propertyNames.isEmpty()) {
        includeList.add("properties");
      }
      if (includeDefinition != null && includeDefinition.getValue().booleanValue() == true) {
        includeList.add("definitions");
      }
      if (includeDesignations != null && includeDesignations.getValue().booleanValue() == true) {
        includeList.add("synonyms");
      }
      if (includeList.size() >= 1) {
        includeList.add("parents");
        includeList.add("children");
      } else {
        includeList.add("minimal");
      }
      includeParam = new IncludeParam(String.join(",", includeList));

      final ValueSet vs = vsList.get(0);
      final ValueSet.ValueSetExpansionComponent vsExpansion =
          new ValueSet.ValueSetExpansionComponent();
      List<Concept> subsetMembers = new ArrayList<Concept>();
      if ((url != null) && !vs.getUrl().equals(url.getValue())) {
        throw FhirUtilityR5.exception(
            "Supplied url "
                + url.getValue()
                + " doesn't match the ValueSet retrieved by the id "
                + id
                + " "
                + vs.getUrl(),
            IssueType.EXCEPTION,
            400);
      }

      if (vs.getUrl() != null && vs.getUrl().contains("?fhir_vs=")) {
        Optional<Concept> conceptOpt =
            osQueryService.getConcept(
                vs.getIdentifier().get(0).getValue(),
                termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true),
                new IncludeParam("inverseAssociations"));
        if (!conceptOpt.isPresent()) {
          logger.warn("Referenced concept not found: {}", vs.getIdentifier().get(0).getValue());
          throw FhirUtilityR5.exception(
              "Referenced concept not found: " + vs.getIdentifier().get(0).getValue(),
              IssueType.EXCEPTION,
              500);
        }
        final List<Association> invAssoc = conceptOpt.get().getInverseAssociations();
        // Batch fetch all members in a single query instead of one getConcept call per
        // member (was O(n) round trips for an n-member subset).
        final List<String> relatedCodes =
            invAssoc.stream().map(Association::getRelatedCode).collect(Collectors.toList());
        if (!relatedCodes.isEmpty()) {
          subsetMembers.addAll(
              osQueryService.getConcepts(
                  relatedCodes,
                  termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true),
                  includeParam));
        }
        vsExpansion.setTotal(subsetMembers.size());
      } else {
        final List<Terminology> terminologies = new ArrayList<>();
        terminologies.add(termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true));
        final SearchCriteria sc = new SearchCriteria();
        sc.setPageSize(count != null ? count.getValue() : 10);
        sc.setFromRecord(offset != null ? offset.getValue() : 0);
        sc.setTerm(filter != null ? filter.getValue() : null);
        sc.setType("contains");

        // Handle sorting if provided
        if (sort != null && !sort.getValue().isEmpty()) {
          String sortValue = sort.getValue();
          boolean ascending = true;

          if (sortValue.startsWith("-")) {
            ascending = false;
            sortValue = sortValue.substring(1);
          }

          // Validate supported sort fields
          if (!java.util.Arrays.asList("code", "display").contains(sortValue)) {
            throw FhirUtilityR5.exception(
                "Unsupported sort field: " + sortValue + ". Supported fields: code, display",
                IssueType.NOTSUPPORTED,
                400);
          }

          // Map FHIR sort fields to Elasticsearch field names
          String elasticSortField = sortValue;
          if ("display".equals(sortValue)) {
            elasticSortField = "normName"; // Map display to normalized name field for sorting
          } else if ("code".equals(sortValue)) {
            elasticSortField = "code"; // Code field can be sorted as-is
          }

          sc.setSort(elasticSortField);
          sc.setAscending(ascending);
        }

        sc.setTerminology(
            terminologies.stream().map(Terminology::getTerminology).collect(Collectors.toList()));
        // Add property names to search criteria if indicated
        if (propertyNames != null && !propertyNames.isEmpty()) {
          sc.setInclude(String.join(",", includeList));
        }
        ConceptResultList subsetMembersList = searchService.findConcepts(terminologies, sc);
        subsetMembers = subsetMembersList.getConcepts();
        vsExpansion.setTotal(Math.toIntExact(subsetMembersList.getTotal()));
      }
      ValueSetExpansionParameterComponent vsParameter;
      vsExpansion.setTimestamp(new Date());
      vsExpansion.setOffset(offset != null ? offset.getValue() : 0);
      if (!subsetMembers.isEmpty()) {
        for (final Concept member : subsetMembers) {
          if (activeOnly != null && activeOnly.getValue() && !member.getActive()) {
            continue;
          }
          final ValueSetExpansionContainsComponent vsContains =
              new ValueSetExpansionContainsComponent();
          vsContains.setSystem(vs.getUrl());
          vsContains.setCode(member.getCode());
          vsContains.setDisplay(member.getName());

          // Add properties to the contains component if they were requested
          if (propertyNames != null && !propertyNames.isEmpty()) {
            // Check if '*' is specified to return all properties
            if (propertyNames.contains("*")) {
              List<String> allProps = getAllPropertyNames(member);
              for (String propertyName : allProps) {
                addConceptProperty(vsContains, member, propertyName);
              }
            } else {
              for (String propertyName : propertyNames) {
                addConceptProperty(vsContains, member, propertyName);
              }
            }
          }
          // Add definitions to the contains component if they were requested
          if (includeDefinition != null
              && includeDefinition.booleanValue()
              && member.getDefinitions() != null) {
            addConceptProperty(vsContains, member, "definition");
          }
          // Add synonyms to the contains component if they were requested
          if (includeDesignations != null
              && includeDesignations.booleanValue()
              && member.getSynonyms() != null) {
            for (Synonym term : member.getSynonyms()) {
              ConceptReferenceDesignationComponent designation =
                  new ConceptReferenceDesignationComponent()
                      .setLanguage("en")
                      .setUse(new Coding(term.getUri(), term.getTermType(), term.getName()))
                      .setValue(term.getName());

              vsContains.addDesignation(designation);
            }
          }
          vsExpansion.addContains(vsContains);
        }
      }
      // Add expansion parameters

      if (filter != null) {
        vsParameter = new ValueSetExpansionParameterComponent();
        vsParameter.setName("filter");
        vsParameter.setValue(filter);
        vsExpansion.addParameter(vsParameter);
      }

      if (count != null) {
        vsParameter = new ValueSetExpansionParameterComponent();
        vsParameter.setName("count");
        vsParameter.setValue(count);
        vsExpansion.addParameter(vsParameter);
      }

      if (offset != null) {
        vsParameter = new ValueSetExpansionParameterComponent();
        vsParameter.setName("offset");
        vsParameter.setValue(offset);
        vsExpansion.addParameter(vsParameter);
      }

      if (includeDefinition != null) {
        vsParameter = new ValueSetExpansionParameterComponent();
        vsParameter.setName("includeDefinition");
        vsParameter.setValue(includeDefinition);
        vsExpansion.addParameter(vsParameter);
      }

      if (includeDesignations != null) {
        vsParameter = new ValueSetExpansionParameterComponent();
        vsParameter.setName("includeDesignations");
        vsParameter.setValue(includeDesignations);
        vsExpansion.addParameter(vsParameter);
      }

      if (activeOnly != null) {
        vsParameter = new ValueSetExpansionParameterComponent();
        vsParameter.setName("activeOnly");
        vsParameter.setValue(activeOnly);
        vsExpansion.addParameter(vsParameter);
      }

      // Add property parameter if properties were specified
      if (properties != null && !properties.isEmpty()) {
        for (StringType property : properties) {
          vsParameter = new ValueSetExpansionParameterComponent();
          vsParameter.setName("property");
          vsParameter.setValue(property);
          vsExpansion.addParameter(vsParameter);
        }
      }

      vs.setExpansion(vsExpansion);
      return vs;
    } catch (final FHIRServerResponseException e) {
      throw e;
    } catch (final Exception e) {
      logger.error("Error occurred: ", e);
      throw FhirUtilityR5.exception("Failed to load value set", IssueType.EXCEPTION, 500);
    }
  }

  /**
   * Validate code implicit.
   *
   * <p>See https://hl7.org/fhir/R5/valueset-operation-validate-code.html
   *
   * @param request the request
   * @param details the details
   * @param url value set canonical URL.
   * @param code the code that is to be validated. If provided, a system or context must be
   *     provided.
   * @param system the system for the code that is to be validated.
   * @param systemVersion the version of the system, if one was provided.
   * @param display the display associated with the code. If provided, a code must be provided.
   * @param coding the coding
   * @return the parameters
   * @throws Exception the exception
   */
  @Operation(name = FhirOperations.OPERATION_VALIDATE_CODE, idempotent = true)
  public Parameters validateCodeImplicit(
      final HttpServletRequest request,
      final ServletRequestDetails details,
      @OperationParam(name = "url") final UriType url,
      // @OperationParam(name = "context") final UriType context,
      // @OperationParam(name = "valueSet") final ValueSet valueSet,
      // @OperationParam(name = "valueSetVersion") final StringType valueSetVersion,
      @OperationParam(name = "code") final CodeType code,
      @OperationParam(name = "system") final UriType system,
      @OperationParam(name = "systemVersion") final StringType systemVersion,
      // @OperationParam(name = "version") final StringType version,
      @OperationParam(name = "display") final StringType display,
      @OperationParam(name = "coding") final Coding coding
      // @OperationParam(name = "codeableConcept") final CodeableConcept codeableConcept,
      // @OperationParam(name = "date") final DateTimeType date,
      // @OperationParam(name = "abstract") final BooleanType abstractt,
      // @OperationParam(name = "displayLanguage") final StringType displayLanguage
      ) throws Exception {
    // check if request is a post, throw exception as we don't support post
    // calls except for coding parameter
    if (request.getMethod().equals("POST")) {
      throw FhirUtilityR5.exception(
          "POST method not supported for " + FhirOperations.OPERATION_VALIDATE_CODE,
          IssueType.NOTSUPPORTED,
          405);
    }
    try {
      FhirUtilityR5.mutuallyRequired("code", code, "system", system, "url", url);
      FhirUtilityR5.mutuallyExclusive("code", code, "coding", coding);
      FhirUtilityR5.mutuallyRequired("system", system, "systemVersion", systemVersion);
      FhirUtilityR5.mutuallyRequired("display", display, "code", code);

      for (final String param :
          new String[] {
            "context",
            "date",
            "abstract",
            "displayLanguage",
            "version",
            "valueSet",
            "valueSetVersion"
          }) {
        FhirUtilityR5.notSupported(request, param);
      }

      UriType urlToLookup = null;
      if (url != null) {
        urlToLookup = url;
      }
      if (coding != null) {
        urlToLookup = coding.getSystemElement();
      }

      final List<ValueSet> list = findPossibleValueSets(null, system, urlToLookup, systemVersion);
      final Parameters params = new Parameters();

      if (!list.isEmpty()) {
        String codeToLookup = "";
        if (code != null) {
          codeToLookup = code.getCode();
        } else if (coding != null) {
          codeToLookup = coding.getCode();
        }
        final ValueSet vs = list.get(0);
        final SearchCriteria sc = new SearchCriteria();
        sc.setTerm(codeToLookup);
        sc.setInclude("minimal");
        sc.setType("exact");
        sc.setFromRecord(0);
        sc.setPageSize(1);
        if (vs.getIdentifier() != null && !vs.getIdentifier().isEmpty()) {
          sc.setSubset(Arrays.asList(vs.getIdentifier().get(0).getValue()));
        }
        final Terminology term =
            termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true);
        sc.setTerminology(Arrays.asList(vs.getTitle()));
        sc.validate(term, metadataService);
        final List<Terminology> terms = Arrays.asList(term);
        final List<Concept> conc = searchService.findConcepts(terms, sc).getConcepts();
        if (!conc.isEmpty()) {
          params.addParameter("display", conc.get(0).getName());
          if (display != null && !display.getValue().equals(conc.get(0).getName())) {
            params.addParameter("result", false);
            params.addParameter(
                "message",
                "The code '"
                    + code
                    + "' was found in this value set, however the display '"
                    + display
                    + "' did not match any designations.");
          } else {
            params.addParameter("result", true);
          }
        } else {
          params.addParameter("result", false);
          params.addParameter("message", "The code '" + codeToLookup + "' was not found.");
        }
      } else {
        params.addParameter("result", false);
        params.addParameter("message", "Unable to find matching value set");
        params.addParameter("url", (url == null ? new UriType("<null>") : url));
        // params.addParameter("version", version);
      }
      return params;
    } catch (final FHIRServerResponseException e) {
      throw e;
    } catch (final Exception e) {
      logger.error("Error occurred: ", e);
      throw FhirUtilityR5.exception("Failed to load value set", IssueType.EXCEPTION, 500);
    }
  }

  /**
   * Validate code instance.
   *
   * <p>See https://hl7.org/fhir/R5/valueset-operation-validate-code.html
   *
   * @param request the request
   * @param details the details
   * @param id the id
   * @param url value set canonical URL.
   * @param code the code that is to be validated. If provided, a system or context must be
   *     provided.
   * @param system the system for the code that is to be validated.
   * @param systemVersion the version of the system, if one was provided.
   * @param display the display associated with the code. If provided, a code must be provided.
   * @param coding the coding
   * @return the parameters
   * @throws Exception the exception
   */
  @Operation(name = FhirOperations.OPERATION_VALIDATE_CODE, idempotent = true)
  public Parameters validateCodeInstance(
      final HttpServletRequest request,
      final ServletRequestDetails details,
      @IdParam final IdType id,
      @OperationParam(name = "url") final UriType url,
      // @OperationParam(name = "context") final UriType context,
      // @OperationParam(name = "valueSet") final ValueSet valueSet,
      // @OperationParam(name = "valueSetVersion") final StringType valueSetVersion,
      @OperationParam(name = "code") final CodeType code,
      @OperationParam(name = "system") final UriType system,
      @OperationParam(name = "systemVersion") final StringType systemVersion,
      // @OperationParam(name = "version") final StringType version,
      @OperationParam(name = "display") final StringType display,
      @OperationParam(name = "coding") final Coding coding
      // @OperationParam(name = "codeableConcept") final CodeableConcept codeableConcept,
      // @OperationParam(name = "date") final DateTimeType date,
      // @OperationParam(name = "abstract") final BooleanType abstractt,
      // @OperationParam(name = "displayLanguage") final StringType displayLanguage
      ) throws Exception {
    // check if request is a post, throw exception as we don't support post
    // calls
    if (request.getMethod().equals("POST")) {
      throw FhirUtilityR5.exception(
          "POST method not supported for " + FhirOperations.OPERATION_VALIDATE_CODE,
          IssueType.NOTSUPPORTED,
          405);
    }
    try {
      FhirUtilityR5.requireAtLeastOneOf("id", id, "code", code, "system", system, "coding", coding);
      FhirUtilityR5.mutuallyExclusive("code", code, "coding", coding);
      FhirUtilityR5.mutuallyRequired("display", display, "code", code);

      for (final String param :
          new String[] {
            "context",
            "date",
            "abstract",
            "displayLanguage",
            "version",
            "valueSet",
            "valueSetVersion"
          }) {
        FhirUtilityR5.notSupported(request, param);
      }

      UriType urlToLookup = null;
      if (url != null) {
        urlToLookup = url;
      }
      if (coding != null) {
        urlToLookup = coding.getSystemElement();
      }

      final List<ValueSet> list = findPossibleValueSets(id, system, null, systemVersion);
      final Parameters params = new Parameters();
      if (!list.isEmpty()) {
        String codeToLookup = "";
        if (code != null) {
          codeToLookup = code.getCode();
        } else if (coding != null) {
          codeToLookup = coding.getCode();
        }
        final ValueSet vs = list.get(0);
        if ((urlToLookup != null) && !vs.getUrl().equals(urlToLookup.getValue())) {
          throw FhirUtilityR5.exception(
              "Supplied url "
                  + urlToLookup
                  + " doesn't match the ValueSet retrieved by the id "
                  + id
                  + " "
                  + vs.getUrl(),
              IssueType.EXCEPTION,
              400);
        }
        final SearchCriteria sc = new SearchCriteria();
        sc.setTerm(codeToLookup);
        sc.setInclude("minimal");
        sc.setType("exact");
        if (vs.getIdentifier() != null && !vs.getIdentifier().isEmpty()) {
          sc.setSubset(Arrays.asList(vs.getIdentifier().get(0).getValue()));
        }

        final Terminology term =
            termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true);
        sc.validate(term, metadataService);
        final List<Terminology> terms = Arrays.asList(term);
        final List<Concept> conc = searchService.findConcepts(terms, sc).getConcepts();

        if (!conc.isEmpty()) {
          params.addParameter("display", conc.get(0).getName());
          if (display != null && !display.getValue().equals(conc.get(0).getName())) {
            params.addParameter("result", false);
            params.addParameter(
                "message",
                "The code '"
                    + code
                    + "' was found in this value set, however the display '"
                    + display
                    + "' did not match any designations.");
          } else {
            params.addParameter("result", true);
          }
        } else {
          params.addParameter("result", false);
          params.addParameter("message", "The code '" + codeToLookup + "' was not found.");
        }
      } else {
        params.addParameter("result", false);
        params.addParameter("message", "Unable to find matching value set");
        params.addParameter("url", (url == null ? new UriType("<null>") : url));
        // params.addParameter("version", version);
      }
      return params;
    } catch (final FHIRServerResponseException e) {
      throw e;
    } catch (final Exception e) {
      logger.error("Error occurred: ", e);
      throw FhirUtilityR5.exception("Failed to load value set", IssueType.EXCEPTION, 500);
    }
  }

  /**
   * Returns the value set.
   *
   * <p>See https://hl7.org/fhir/R5/valueset.html
   *
   * @param id the id
   * @return the value set
   * @throws Exception the exception
   */
  @Read
  public ValueSet getValueSet(@IdParam final IdType id) throws Exception {
    try {
      if (id.hasVersionIdPart()) {
        // If someone somehow passes a versioned ID to read, delegate to vread
        return vread(id);
      }
      final List<ValueSet> candidates = findPossibleValueSets(id, null, null, null);
      for (final ValueSet set : candidates) {
        if (id.getIdPart().equals(set.getId())) {
          return set;
        }
      }
      throw FhirUtilityR5.exception(
          "Value set not found = " + (id.getIdPart()), IssueType.NOTFOUND, 404);

    } catch (final FHIRServerResponseException e) {
      throw e;
    } catch (final Exception e) {
      logger.error("Unexpected exception", e);
      throw FhirUtilityR5.exception("Failed to get value set", IssueType.EXCEPTION, 500);
    }
  }

  /**
   * Helper method to find possible value sets.
   *
   * @param id the id
   * @param system the system
   * @param url the url
   * @param version the version
   * @return the list
   * @throws Exception the exception
   */
  public List<ValueSet> findPossibleValueSets(
      final IdType id, final UriType system, final UriType url, final StringType version)
      throws Exception {
    // If no ID and no url are specified, no code systems match
    if (id == null && url == null) {
      return new ArrayList<>(0);
    }

    final List<Terminology> terms = termUtils.getIndexedTerminologies(osQueryService);
    Collections.sort(terms, TerminologyUtils.SORT_LATEST_MONTHLY);

    final List<ValueSet> list = new ArrayList<ValueSet>();
    final Map<String, Terminology> map = new HashMap<>();
    for (final Terminology terminology : terms) {
      map.put(terminology.getTerminology(), terminology);
      final ValueSet vs = FhirUtilityR5.toR5VS(terminology);
      // Skip non-matching
      if (id != null && !id.getIdPart().equals(vs.getId())) {
        //      logger.debug("  SKIP id mismatch = " + vs.getId());
        continue;
      }
      if (url != null && !url.getValue().equals(vs.getUrl())) {
        //    logger.debug("  SKIP url mismatch = " + vs.getUrl());
        continue;
      }
      if (system != null && !system.getValue().equals(vs.getTitle())) {
        //   logger.debug("  SKIP system mismatch = " + vs.getTitle());
        continue;
      }
      if (version != null && !version.getValue().equals(vs.getVersion())) {
        // logger.debug("  SKIP version mismatch = " + vs.getVersion());
        continue;
      }
      list.add(vs);
    }
    // This currently only gets latest monthly subsets, not earlier versions
    final List<Concept> subsets = getNcitSubsets();
    final Set<Concept> subsetsAsConcepts =
        subsets.stream().flatMap(Concept::streamSelfAndChildren).collect(Collectors.toSet());

    for (final Concept subset : subsetsAsConcepts) {
      final ValueSet vs = FhirUtilityR5.toR5VS(map.get(subset.getTerminology()), subset);
      // Skip non-matching
      if (id != null && !id.getIdPart().equals(vs.getId())) {
        // logger.debug("  SKIP id mismatch = " + vs.getId());
        continue;
      }
      if (url != null && !url.getValue().equals(vs.getUrl())) {
        //  logger.debug("  SKIP url mismatch = " + vs.getUrl());
        continue;
      }
      if (system != null && !system.getValue().equals(vs.getTitle())) {
        // logger.debug("  SKIP system mismatch = " + vs.getTitle());
        continue;
      }
      list.add(vs);
    }

    return list;
  }

  /**
   * Helper method to extract a property value from a concept.
   *
   * @param vsContains the vs contains
   * @param concept The concept
   * @param propertyName The name of the property to retrieve
   * @return The property value, or null if not found
   */
  private void addConceptProperty(
      ValueSetExpansionContainsComponent vsContains, Concept concept, String propertyName) {

    if (propertyName.equals("active")) {
      Boolean active = concept.getActive();
      vsContains.addProperty(
          new ConceptPropertyComponent()
              .setCode("active")
              .setValue(new BooleanType(active != null ? active : true)));
    } else if (propertyName.contains("parent")) {
      for (final Concept parent : concept.getParents()) {
        vsContains.addProperty(
            new ConceptPropertyComponent()
                .setCode("parent")
                .setValue(new Coding().setCode(parent.getCode())));
      }
    } else if (propertyName.contains("child")) {
      for (final Concept child : concept.getChildren()) {
        vsContains.addProperty(
            new ConceptPropertyComponent()
                .setCode("child")
                .setValue(new Coding().setCode(child.getCode())));
      }
    } else if (propertyName.contains("definition")) {
      for (final Definition def : concept.getDefinitions()) {
        vsContains.addProperty(
            new ConceptPropertyComponent()
                .setCode("definition")
                .setValue(new StringType(def.getDefinition())));
      }
    } else if (concept.getProperties().stream().anyMatch(p -> p.getType().equals(propertyName))) {
      concept.getProperties().stream()
          .filter(p -> p.getType().equals(propertyName))
          .forEach(
              p -> {
                vsContains.addProperty(
                    new ConceptPropertyComponent()
                        .setCode(propertyName)
                        .setValue(new StringType(p.getValue().toString())));
              });
    } else {
      // if (!notFoundSeen.contains(property)) {
      logger.warn("Requested property not found = " + propertyName);
      // notFoundSeen.add(property);
      // }
    }
  }

  /**
   * Gets all available property names for a concept.
   *
   * @param concept the concept
   * @return list of all available property names
   */
  private List<String> getAllPropertyNames(Concept concept) {
    List<String> allPropertyNames = new ArrayList<>();

    // Add standard properties
    allPropertyNames.add("active");

    // Add parent if concept has parents
    if (concept.getParents() != null && !concept.getParents().isEmpty()) {
      allPropertyNames.add("parent");
    }

    // Add child if concept has children
    if (concept.getChildren() != null && !concept.getChildren().isEmpty()) {
      allPropertyNames.add("child");
    }

    // Add definition if concept has definitions
    if (concept.getDefinitions() != null && !concept.getDefinitions().isEmpty()) {
      allPropertyNames.add("definition");
    }

    // Add all custom properties
    if (concept.getProperties() != null) {
      concept.getProperties().stream()
          .map(Property::getType)
          .distinct()
          .forEach(allPropertyNames::add);
    }

    return allPropertyNames;
  }

  /**
   * Gets the value set history.
   *
   * @param id the id
   * @return the value set history
   */
  @History(type = ValueSet.class)
  public List<ValueSet> getValueSetHistory(@IdParam IdType id) {
    List<ValueSet> history = new ArrayList<>();
    try {
      final List<ValueSet> candidates = findPossibleValueSets(id, null, null, null);
      for (final ValueSet cs : candidates) {
        if (id.getIdPart().equals(cs.getId())) {
          history.add(cs);
        }
      }
      if (history.isEmpty()) {
        throw FhirUtilityR5.exception(
            "Value set not found = " + (id == null ? "null" : id.getIdPart()),
            IssueType.NOTFOUND,
            404);
      }
    } catch (final FHIRServerResponseException e) {
      throw e;
    } catch (final Exception e) {
      logger.error("Unexpected exception", e);
      throw FhirUtilityR5.exception("Failed to get value set", IssueType.EXCEPTION, 500);
    }

    // Make sure each ValueSet has proper metadata for history
    for (ValueSet cs : history) {
      if (cs.getMeta() == null) {
        cs.setMeta(new Meta());
      }
      if (cs.getMeta().getVersionId() == null) {
        cs.getMeta().setVersionId("1"); // Set appropriate version
      }
      if (cs.getMeta().getLastUpdated() == null) {
        cs.getMeta().setLastUpdated(new Date());
      }
    }

    return history;
  }

  /**
   * Vread.
   *
   * @param versionedId the versioned id
   * @return the value set
   */
  @Read(version = true)
  public ValueSet vread(@IdParam IdType versionedId) {
    String resourceId = versionedId.getIdPart();
    String versionId = versionedId.getVersionIdPart(); // "1"

    logger.info("Looking for resource: {} version: {}", resourceId, versionId);

    try {
      // If no version is specified in a vread call, this shouldn't happen
      // but if it does, delegate to regular read
      if (!versionedId.hasVersionIdPart()) {
        logger.warn("VRead called without version ID, delegating to regular read");
        return getValueSet(new IdType(versionedId.getIdPart()));
      }

      final List<ValueSet> candidates = findPossibleValueSets(versionedId, null, null, null);
      logger.info("Found {} candidates", candidates.size());

      for (final ValueSet cs : candidates) {
        String csId = cs.getId();
        String csVersionId = cs.getMeta() != null ? cs.getMeta().getVersionId() : null;

        logger.info("Checking candidate: id={}, versionId={}", csId, csVersionId);

        if (resourceId.equals(csId)) {
          // If the ValueSet doesn't have a version ID, treat it as version "1"
          String effectiveVersionId = (csVersionId != null) ? csVersionId : "1";

          if (versionId.equals(effectiveVersionId)) {
            // Make sure the returned ValueSet has the version ID set
            if (cs.getMeta() == null) {
              cs.setMeta(new Meta());
            }
            cs.getMeta().setVersionId("1");
            cs.getMeta().setLastUpdated(new Date()); // Optional: set timestamp

            logger.info("Found matching version!");
            return cs;
          }
        }
      }

      throw FhirUtilityR5.exception(
          "Value set version not found: " + resourceId + " version " + versionId,
          IssueType.NOTFOUND,
          404);
    } catch (final FHIRServerResponseException e) {
      throw e; // Re-throw FHIR exceptions as-is
    } catch (final Exception e) {
      logger.error("Unexpected exception in vread", e);
      throw FhirUtilityR5.exception("Failed to get value set version", IssueType.EXCEPTION, 500);
    }
  }

  /**
   * Expand value set.
   *
   * @param request the request
   * @param valueSet the value set
   * @param version the version
   * @param filter the filter
   * @param count the count
   * @param offset the offset
   * @param includeDesignations the include designations
   * @param includeDefinition the include definition
   * @param activeOnly the active only
   * @return the value set
   * @throws Exception the exception
   */
  private ValueSet expandValueSet(
      final HttpServletRequest request,
      final ValueSet valueSet,
      final StringType version,
      final String filter,
      final IntegerType originalCount,
      final IntegerType originalOffset,
      final int count,
      final int offset,
      final BooleanType originalIncludeDesignations,
      final BooleanType originalIncludeDefinition,
      final BooleanType originalActiveOnly,
      final boolean includeDesignations,
      final boolean includeDefinition,
      final boolean activeOnly)
      throws Exception {

    FhirUtilityR5.notSupportedSearchParams(request);

    // Validate input ValueSet
    if (valueSet == null) {
      throw new InvalidRequestException("ValueSet resource is required for expansion");
    }

    if (valueSet.getCompose() == null || valueSet.getCompose().isEmpty()) {
      throw new InvalidRequestException("ValueSet must contain a compose definition for expansion");
    }

    try {
      // Create the expanded ValueSet
      ValueSet expandedValueSet = new ValueSet();
      expandedValueSet.setId(valueSet.getId());
      expandedValueSet.setUrl(valueSet.getUrl());
      expandedValueSet.setVersion(valueSet.getVersion());
      expandedValueSet.setName(valueSet.getName());
      expandedValueSet.setTitle(valueSet.getTitle());
      expandedValueSet.setStatus(valueSet.getStatus());
      expandedValueSet.setDescription(valueSet.getDescription());

      // Process expansion
      List<ValueSetExpansionContainsComponent> expandedConcepts =
          expandCompose(
              valueSet.getCompose(), filter, activeOnly, includeDesignations, includeDefinition);

      // Apply pagination
      int startIndex = offset;
      int maxResults = count;

      List<ValueSetExpansionContainsComponent> paginatedConcepts =
          applyPagination(expandedConcepts, startIndex, maxResults);

      // Build expansion
      ValueSet.ValueSetExpansionComponent expansion = new ValueSet.ValueSetExpansionComponent();
      expansion.setIdentifier(generateExpansionId());
      expansion.setTimestamp(new Date());
      expansion.setTotal(expandedConcepts.size());
      expansion.setContains(paginatedConcepts);

      // Add expansion parameters (use original parameters to avoid showing defaults)
      addExpansionParameters(
          expansion,
          filter,
          originalCount != null ? originalCount.getValue() : null,
          originalOffset != null && originalOffset.getValue() > 0
              ? originalOffset.getValue()
              : null,
          originalIncludeDesignations != null ? originalIncludeDesignations.getValue() : null,
          originalIncludeDefinition != null ? originalIncludeDefinition.getValue() : null,
          originalActiveOnly != null ? originalActiveOnly.getValue() : null,
          null // propertyNames not available in this method scope
          );

      expandedValueSet.setExpansion(expansion);

      logger.info(
          "Expanded ValueSet {} with {} concepts", valueSet.getUrl(), expandedConcepts.size());

      return expandedValueSet;

    } catch (InvalidRequestException e) {
      // Re-throw InvalidRequestException (including too-costly errors) without wrapping
      throw e;
    } catch (Exception e) {
      logger.error("Error expanding ValueSet: " + valueSet.getUrl(), e);
      throw new InternalErrorException("Error during ValueSet expansion: " + e.getMessage());
    }
  }

  /**
   * Expand compose.
   *
   * @param compose the compose
   * @param textFilter the text filter
   * @param activeOnly the active only
   * @param includeDesignations the include designations
   * @param includeDefinitions the include definitions
   * @return the list
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> expandCompose(
      ValueSet.ValueSetComposeComponent compose,
      String textFilter,
      boolean activeOnly,
      boolean includeDesignations,
      boolean includeDefinitions)
      throws Exception {

    List<ValueSetExpansionContainsComponent> allConcepts = new ArrayList<>();

    // Process includes
    if (compose.hasInclude()) {
      for (ValueSet.ConceptSetComponent include : compose.getInclude()) {
        List<ValueSetExpansionContainsComponent> includedConcepts =
            processInclude(
                include, textFilter, activeOnly, includeDesignations, includeDefinitions);
        allConcepts.addAll(includedConcepts);
      }
    }

    // Process excludes
    if (compose.hasExclude()) {
      for (ValueSet.ConceptSetComponent exclude : compose.getExclude()) {
        List<ValueSetExpansionContainsComponent> excludedConcepts =
            processExclude(exclude, activeOnly);
        allConcepts = filterOutExcludedConcepts(allConcepts, excludedConcepts);
      }
    }

    // Remove duplicates and sort
    return deduplicateAndSort(allConcepts);
  }

  /**
   * Process include.
   *
   * @param include the include
   * @param textFilter the text filter
   * @param activeOnly the active only
   * @param includeDesignations the include designations
   * @param includeDefinitions the include definitions
   * @return the list
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> processInclude(
      ValueSet.ConceptSetComponent include,
      String textFilter,
      boolean activeOnly,
      boolean includeDesignations,
      boolean includeDefinitions)
      throws Exception {

    List<ValueSetExpansionContainsComponent> concepts = new ArrayList<>();

    // Handle direct concept inclusion
    if (include.hasConcept()) {
      final Terminology conceptTerminology =
          getTerminologyForSystem(include.getSystem(), include.getVersion());

      if (conceptTerminology == null) {
        logger.warn("No terminology found for system: {}", include.getSystem());
      } else {
        // Batch fetch every requested concept once, instead of up to 3 getConcept calls per
        // concept (display lookup, active check, designations/definitions) -- was O(n) round
        // trips.
        final IncludeParam conceptIncludeParam = new IncludeParam();
        if (includeDesignations) {
          conceptIncludeParam.setSynonyms(true);
        }
        if (includeDefinitions) {
          conceptIncludeParam.setDefinitions(true);
        }
        final List<String> requestedCodes =
            include.getConcept().stream()
                .map(ValueSet.ConceptReferenceComponent::getCode)
                .collect(Collectors.toList());
        final Map<String, Concept> fetchedConcepts =
            osQueryService.getConceptsAsMap(
                requestedCodes, conceptTerminology, conceptIncludeParam);

        for (ValueSet.ConceptReferenceComponent concept : include.getConcept()) {
          final Concept fetched = fetchedConcepts.get(concept.getCode());

          if (fetched == null) {
            logger.warn("Skipping invalid concept: {}#{}", include.getSystem(), concept.getCode());
            continue; // Skip invalid concepts - they don't exist in the terminology
          }
          final String authoritativeDisplay = fetched.getName();

          // Check if input display matches authoritative display
          if (concept.hasDisplay() && !concept.getDisplay().equals(authoritativeDisplay)) {
            logger.warn(
                "Display mismatch for {}#{}: input='{}', authoritative='{}'",
                include.getSystem(),
                concept.getCode(),
                concept.getDisplay(),
                authoritativeDisplay);
            // Continue with authoritative display, but log the mismatch
          }

          ValueSetExpansionContainsComponent contains = new ValueSetExpansionContainsComponent();
          contains.setSystem(include.getSystem());
          contains.setCode(concept.getCode());
          contains.setDisplay(authoritativeDisplay); // Always use authoritative display

          // Apply filters
          final boolean passesActive =
              !activeOnly || (fetched.getActive() != null && fetched.getActive());
          if (passesTextFilter(contains, textFilter)
              && passesActive
              && passesVersion(contains, include.getVersion())) {
            // Add designations/definitions directly from the batch-fetched concept
            if (includeDesignations && fetched.getSynonyms() != null) {
              for (Synonym term : fetched.getSynonyms()) {
                if (term.getTermType() != null && term.getName() != null) {
                  ConceptReferenceDesignationComponent designation =
                      new ConceptReferenceDesignationComponent()
                          .setLanguage("en")
                          .setUse(new Coding(term.getUri(), term.getTermType(), term.getName()))
                          .setValue(term.getName());
                  contains.addDesignation(designation);
                }
              }
            }
            if (includeDefinitions) {
              addConceptProperty(contains, fetched, "definition");
            }
            concepts.add(contains);
          }
        }
      }
    }

    // Handle value set inclusion -- must run before filter-based inclusion below, so that a
    // property/exclusion filter combined with a valueSet reference on the same include actually
    // restricts the valueSet's concepts (previously this combination silently dropped the
    // filter, since it ran only over whatever hasConcept()/conceptFilters had already added).
    if (include.hasValueSet()) {
      for (CanonicalType valueSetUrl : include.getValueSet()) {
        List<ValueSetExpansionContainsComponent> referencedConcepts =
            expandReferencedValueSet(
                valueSetUrl, textFilter, activeOnly, includeDesignations, includeDefinitions);
        concepts.addAll(referencedConcepts);
      }
    }

    // Handle filter-based inclusion
    if (include.hasFilter()) {
      // Separate concept-based filters from property-based filters and exclusion filters
      List<ValueSet.ConceptSetFilterComponent> conceptFilters = new ArrayList<>();
      List<ValueSet.ConceptSetFilterComponent> propertyFilters = new ArrayList<>();
      List<ValueSet.ConceptSetFilterComponent> exclusionFilters = new ArrayList<>();

      for (ValueSet.ConceptSetFilterComponent filter : include.getFilter()) {
        if ("concept".equals(filter.getProperty())) {
          if ("not-in".equals(filter.getOp().toCode())
              || "is-not-a".equals(filter.getOp().toCode())) {
            exclusionFilters.add(filter);
          } else {
            conceptFilters.add(filter);
          }
        } else if ("=".equals(filter.getOp().toCode())
            || "exists".equals(filter.getOp().toCode())) {
          propertyFilters.add(filter);
        } else {
          conceptFilters.add(
              filter); // Handle as concept filter for unsupported property operations
        }
      }

      // Apply concept-based filters first. Every filter in an include must hold, so a concept is
      // kept only if each concept filter finds it.
      List<ValueSetExpansionContainsComponent> conceptFilterMatches = null;
      for (ValueSet.ConceptSetFilterComponent filter : conceptFilters) {
        List<ValueSetExpansionContainsComponent> filteredConcepts =
            applyConceptFilter(
                include.getSystem(),
                include.getVersion(),
                filter,
                textFilter,
                activeOnly,
                includeDesignations);

        // Apply version filtering to filter-based concepts with optimization
        if (include.hasVersion()) {
          filteredConcepts =
              applyVersionFilterOptimized(
                  filteredConcepts, include.getSystem(), include.getVersion());
        }

        conceptFilterMatches =
            conceptFilterMatches == null
                ? filteredConcepts
                : getSharedConcepts(conceptFilterMatches, filteredConcepts);
      }
      if (conceptFilterMatches != null) {
        concepts.addAll(conceptFilterMatches);
      }

      // With nothing else to start from, a child or parent filter finds its concepts directly:
      // child = X finds X's parents and parent = X finds X's children.
      final boolean hasStartingConcepts =
          !conceptFilters.isEmpty() || include.hasConcept() || include.hasValueSet();
      final Optional<ValueSet.ConceptSetFilterComponent> startingRelativeFilter =
          propertyFilters.stream().filter(this::getIsRelativeFilter).findFirst();
      if (!hasStartingConcepts && startingRelativeFilter.isPresent()) {
        concepts.addAll(
            fetchRelativeFilterConcepts(
                include, startingRelativeFilter.get(), textFilter, activeOnly));
        propertyFilters.remove(startingRelativeFilter.get());
      }

      // Apply property-based filters to existing concepts
      if (!propertyFilters.isEmpty()) {
        Terminology selectedTerminology =
            getTerminologyForSystem(include.getSystem(), include.getVersion());

        if (selectedTerminology != null) {
          // OPTIMIZATION: Apply version filtering FIRST to potentially eliminate all concepts early
          if (include.hasVersion()) {
            concepts =
                applyVersionFilterOptimized(concepts, include.getSystem(), include.getVersion());
            logger.debug("Version filtering reduced concepts to {}", concepts.size());

            // If version filtering eliminated all concepts, skip property filtering
            if (concepts.isEmpty()) {
              logger.debug(
                  "Version filtering eliminated all concepts, skipping property filtering");
            }
          }

          // Apply property filters only if we still have concepts
          if (!concepts.isEmpty()) {
            // Apply property filters with limited batch size to prevent timeout
            int maxConceptsForPropertyFiltering = 10000; // Limit to prevent timeout
            if (concepts.size() > maxConceptsForPropertyFiltering) {
              logger.debug(
                  "Too many concepts ({}) for property filtering, returning too-costly error",
                  concepts.size());
              InvalidRequestException exception =
                  new InvalidRequestException(
                      "ValueSet expansion is too costly ("
                          + concepts.size()
                          + " concepts exceed limit of "
                          + maxConceptsForPropertyFiltering
                          + ")");
              OperationOutcome oo = new OperationOutcome();
              OperationOutcome.OperationOutcomeIssueComponent issue = oo.addIssue();
              issue.setCode(OperationOutcome.IssueType.TOOCOSTLY);
              issue.setSeverity(OperationOutcome.IssueSeverity.ERROR);
              issue.setDiagnostics(
                  "ValueSet expansion is too costly ("
                      + concepts.size()
                      + " concepts exceed limit of "
                      + maxConceptsForPropertyFiltering
                      + ")");
              exception.setOperationOutcome(oo);
              throw exception;
            }

            // Batch fetch properties for every remaining candidate once, instead of one
            // getConcept call per candidate per filter (was O(n * filters) round trips).
            // Parents and children are fetched only when a child or parent filter needs them.
            final boolean hasRelativeFilter =
                propertyFilters.stream().anyMatch(this::getIsRelativeFilter);
            final Map<String, Concept> propertyLookup =
                osQueryService.getConceptsAsMap(
                    concepts.stream()
                        .map(ValueSetExpansionContainsComponent::getCode)
                        .collect(Collectors.toList()),
                    selectedTerminology,
                    new IncludeParam(
                        hasRelativeFilter ? "properties,parents,children" : "properties"));

            for (ValueSet.ConceptSetFilterComponent filter : propertyFilters) {
              logger.debug(
                  "Applying property filter '{}' {} '{}' to {} concepts",
                  filter.getProperty(),
                  filter.getOp().toCode(),
                  filter.getValue(),
                  concepts.size());

              concepts =
                  concepts.stream()
                      .filter(
                          concept -> {
                            try {
                              final Concept fetched = propertyLookup.get(concept.getCode());
                              if (getIsRelativeFilter(filter)) {
                                return conceptHasRelative(
                                    fetched, filter.getProperty(), filter.getValue().trim());
                              } else if ("=".equals(filter.getOp().toCode())) {
                                return conceptHasPropertyValue(
                                    fetched, filter.getProperty(), filter.getValue().trim());
                              } else if ("exists".equals(filter.getOp().toCode())) {
                                boolean shouldExist =
                                    "true".equalsIgnoreCase(filter.getValue().trim());
                                return conceptHasProperty(
                                    fetched, filter.getProperty(), shouldExist);
                              }
                              return false;
                            } catch (Exception e) {
                              logger.warn(
                                  "Error checking property filter '{}' {} '{}' for concept {}: {}",
                                  filter.getProperty(),
                                  filter.getOp().toCode(),
                                  filter.getValue(),
                                  concept.getCode(),
                                  e.getMessage());
                              return false;
                            }
                          })
                      .collect(Collectors.toList());

              logger.debug("Property filter reduced concepts to {}", concepts.size());
            }
          }
        } else {
          logger.warn(
              "No terminology found for system: {} - cannot apply property filters",
              include.getSystem());
        }
      }

      // Apply exclusion filters to existing concepts
      if (!exclusionFilters.isEmpty() && !concepts.isEmpty()) {
        Terminology selectedTerminology =
            getTerminologyForSystem(include.getSystem(), include.getVersion());

        if (selectedTerminology != null) {
          for (ValueSet.ConceptSetFilterComponent filter : exclusionFilters) {
            concepts = applyExclusionFilter(concepts, filter, selectedTerminology);
          }

          // Apply version filtering after exclusion filters with optimization
          if (include.hasVersion()) {
            concepts =
                applyVersionFilterOptimized(concepts, include.getSystem(), include.getVersion());
          }
        } else {
          logger.warn(
              "No terminology found for system: {} - cannot apply exclusion filters",
              include.getSystem());
        }
      } else if (!exclusionFilters.isEmpty()) {
        logger.warn(
            "Exclusion filters found but no concepts to filter. Exclusion filters require explicit"
                + " concept list or concept-based filters.");
      }
    }

    return concepts;
  }

  /**
   * Process exclude.
   *
   * @param exclude the exclude
   * @param activeOnly the active only
   * @return the list
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> processExclude(
      ValueSet.ConceptSetComponent exclude, boolean activeOnly) throws Exception {

    List<ValueSetExpansionContainsComponent> concepts = new ArrayList<>();

    // Handle value set exclusion first (similar to include.valueSet processing)
    if (exclude.hasValueSet()) {
      for (CanonicalType valueSetUrl : exclude.getValueSet()) {
        List<ValueSetExpansionContainsComponent> referencedConcepts =
            expandReferencedValueSet(valueSetUrl, null, activeOnly, false, false);
        concepts.addAll(referencedConcepts);
      }
    }

    // Handle direct concept exclusion
    if (exclude.hasConcept()) {
      final Terminology conceptTerminology =
          getTerminologyForSystem(exclude.getSystem(), exclude.getVersion());

      if (conceptTerminology == null) {
        logger.warn("No terminology found for system: {}", exclude.getSystem());
      } else {
        // Batch fetch every requested concept once, instead of one getConcept call per
        // concept for display plus another for the active check -- was O(n) round trips.
        final List<String> requestedCodes =
            exclude.getConcept().stream()
                .map(ValueSet.ConceptReferenceComponent::getCode)
                .collect(Collectors.toList());
        final Map<String, Concept> fetchedConcepts =
            osQueryService.getConceptsAsMap(
                requestedCodes, conceptTerminology, new IncludeParam("minimal"));

        for (ValueSet.ConceptReferenceComponent concept : exclude.getConcept()) {
          final Concept fetched = fetchedConcepts.get(concept.getCode());

          if (fetched == null) {
            logger.warn(
                "Skipping invalid exclude concept: {}#{}", exclude.getSystem(), concept.getCode());
            continue; // Skip invalid concepts - they don't exist in the terminology
          }
          final String authoritativeDisplay = fetched.getName();

          // Check if input display matches authoritative display
          if (concept.hasDisplay() && !concept.getDisplay().equals(authoritativeDisplay)) {
            logger.warn(
                "Display mismatch for exclude {}#{}: input='{}', authoritative='{}'",
                exclude.getSystem(),
                concept.getCode(),
                concept.getDisplay(),
                authoritativeDisplay);
            // Continue with authoritative display, but log the mismatch
          }

          ValueSetExpansionContainsComponent contains = new ValueSetExpansionContainsComponent();
          contains.setSystem(exclude.getSystem());
          contains.setCode(concept.getCode());
          contains.setDisplay(authoritativeDisplay); // Always use authoritative display

          // Apply filters
          final boolean passesActive =
              !activeOnly || (fetched.getActive() != null && fetched.getActive());
          if (passesActive && passesVersion(contains, exclude.getVersion())) {
            concepts.add(contains);
          }
        }
      }
    }

    // Handle filter-based exclusion
    if (exclude.hasFilter()) {
      // Separate concept-based filters from property-based filters and exclusion filters
      List<ValueSet.ConceptSetFilterComponent> conceptFilters = new ArrayList<>();
      List<ValueSet.ConceptSetFilterComponent> propertyFilters = new ArrayList<>();
      List<ValueSet.ConceptSetFilterComponent> exclusionFilters = new ArrayList<>();

      for (ValueSet.ConceptSetFilterComponent filter : exclude.getFilter()) {
        if ("concept".equals(filter.getProperty())) {
          if ("not-in".equals(filter.getOp().toCode())
              || "is-not-a".equals(filter.getOp().toCode())) {
            exclusionFilters.add(filter);
          } else {
            conceptFilters.add(filter);
          }
        } else if ("=".equals(filter.getOp().toCode())
            || "exists".equals(filter.getOp().toCode())) {
          propertyFilters.add(filter);
        } else {
          conceptFilters.add(
              filter); // Handle as concept filter for unsupported property operations
        }
      }

      // Apply concept-based filters first. As for includes, every filter must hold.
      List<ValueSetExpansionContainsComponent> conceptFilterMatches = null;
      for (ValueSet.ConceptSetFilterComponent filter : conceptFilters) {
        List<ValueSetExpansionContainsComponent> filteredConcepts =
            applyConceptFilter(
                exclude.getSystem(), exclude.getVersion(), filter, null, activeOnly, false);
        conceptFilterMatches =
            conceptFilterMatches == null
                ? filteredConcepts
                : getSharedConcepts(conceptFilterMatches, filteredConcepts);
      }
      if (conceptFilterMatches != null) {
        concepts.addAll(conceptFilterMatches);
      }

      // As for includes, a child or parent filter with nothing else to start from finds its
      // concepts directly.
      final boolean hasStartingConcepts =
          !conceptFilters.isEmpty() || exclude.hasConcept() || exclude.hasValueSet();
      final Optional<ValueSet.ConceptSetFilterComponent> startingRelativeFilter =
          propertyFilters.stream().filter(this::getIsRelativeFilter).findFirst();
      if (!hasStartingConcepts && startingRelativeFilter.isPresent()) {
        concepts.addAll(
            fetchRelativeFilterConcepts(exclude, startingRelativeFilter.get(), null, activeOnly));
        propertyFilters.remove(startingRelativeFilter.get());
      }

      // Apply property-based filters to existing concepts
      if (!propertyFilters.isEmpty()) {
        Terminology selectedTerminology =
            getTerminologyForSystem(exclude.getSystem(), exclude.getVersion());

        if (selectedTerminology != null) {
          for (ValueSet.ConceptSetFilterComponent filter : propertyFilters) {
            concepts = applyPropertyFilterToConcepts(concepts, filter, selectedTerminology);
          }
        } else {
          logger.warn("No terminology found for exclude system: {}", exclude.getSystem());
        }
      }

      // Apply exclusion filters last to remove concepts from the final set
      if (!exclusionFilters.isEmpty() && !concepts.isEmpty()) {
        Terminology selectedTerminology =
            getTerminologyForSystem(exclude.getSystem(), exclude.getVersion());

        if (selectedTerminology != null) {
          for (ValueSet.ConceptSetFilterComponent filter : exclusionFilters) {
            concepts = applyExclusionFilter(concepts, filter, selectedTerminology);
          }
        } else {
          logger.warn(
              "No terminology found for exclude exclusion filters: {}", exclude.getSystem());
        }
      } else if (!exclusionFilters.isEmpty()) {
        logger.warn(
            "Exclusion filters found in exclude but no concepts to filter. Exclusion filters"
                + " require explicit concept list or concept-based filters.");
      }
    }

    return concepts;
  }

  /**
   * Apply concept filter.
   *
   * @param system the system
   * @param version the requested system version, or null for the default
   * @param filter the filter
   * @param textFilter the text filter
   * @param activeOnly the active only
   * @param includeDesignations the include designations
   * @return the list
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> applyConceptFilter(
      String system,
      String version,
      ValueSet.ConceptSetFilterComponent filter,
      String textFilter,
      boolean activeOnly,
      boolean includeDesignations)
      throws Exception {

    List<ValueSetExpansionContainsComponent> compList = new ArrayList<>();

    Terminology selectedTerminology = getTerminologyForSystem(system, version);

    IncludeParam includeParam = new IncludeParam();
    if (includeDesignations) {
      includeParam.setSynonyms(true);
    }

    // descendants and self of the given code
    if ("concept".equals(filter.getProperty()) && "is-a".equals(filter.getOp().toCode())) {
      includeParam.setDescendant(true);
      compList =
          processDescendents(
              system, filter, selectedTerminology, textFilter, activeOnly, includeParam, compList);
    } else
    // descendants of the given code
    if ("concept".equals(filter.getProperty()) && "descendent-of".equals(filter.getOp().toCode())) {
      includeParam.setDescendant(true);
      compList =
          processDescendents(
              system, filter, selectedTerminology, textFilter, activeOnly, includeParam, compList);
    } else
    // descendants of the given code if they are leaf nodes
    if ("concept".equals(filter.getProperty())
        && "descendent-leaf".equals(filter.getOp().toCode())) {
      includeParam.setDescendant(true);
      compList =
          processDescendents(
              system, filter, selectedTerminology, textFilter, activeOnly, includeParam, compList);
    } else
    // children of the given code
    if ("concept".equals(filter.getProperty()) && "child-of".equals(filter.getOp().toCode())) {
      includeParam.setChildren(true);
      compList =
          processDescendents(
              system, filter, selectedTerminology, textFilter, activeOnly, includeParam, compList);
    } else
    // anscestors of the given code
    if ("concept".equals(filter.getProperty()) && "generalizes".equals(filter.getOp().toCode())) {
      List<Concept> ancestors =
          osQueryService.getAncestors(filter.getValue().trim(), selectedTerminology);
      for (Concept ancestor : ancestors) {
        ValueSetExpansionContainsComponent contains = new ValueSetExpansionContainsComponent();
        contains.setSystem(system);
        contains.setCode(ancestor.getCode());
        contains.setDisplay(ancestor.getName());
        compList.add(contains);
      }
    } else
    // concept is in filter list
    if ("concept".equals(filter.getProperty()) && "in".equals(filter.getOp().toCode())) {
      // Parse the comma-separated list of codes
      String[] codes = filter.getValue().split(",");

      for (String code : codes) {
        String trimmedCode = code.trim();
        // Look up each concept by code
        Optional<Concept> concept =
            osQueryService.getConcept(trimmedCode, selectedTerminology, includeParam);
        if (concept.isPresent()) {
          ValueSetExpansionContainsComponent contains = new ValueSetExpansionContainsComponent();
          contains.setSystem(system);
          contains.setCode(trimmedCode);
          contains.setDisplay(concept.get().getName());
          compList.add(contains);
        }
      }
    } else {
      throw FhirUtilityR5.exception(
          "ValueSet filter not supported with property "
              + filter.getProperty()
              + " and operation "
              + filter.getOp().toCode()
              + ". Supported operations: concept filters (is-a, descendent-of, descendent-leaf,"
              + " child-of, generalizes, in, not-in, is-not-a) and property filters (=, exists) "
              + FhirOperations.OPERATION_EXPAND,
          IssueType.NOTSUPPORTED,
          405);
    }

    // is-a requires self concept to be added
    if ("is-a".equals(filter.getOp().toCode()) || "generalizes".equals(filter.getOp().toCode())) {
      Optional<Concept> conceptOpt =
          osQueryService.getConcept(filter.getValue(), selectedTerminology, includeParam);
      if (conceptOpt.isPresent()) {
        Concept concept = conceptOpt.get();
        final ValueSet.ValueSetExpansionContainsComponent vsContains =
            new ValueSet.ValueSetExpansionContainsComponent();
        vsContains.setSystem(system);
        vsContains.setCode(concept.getCode());
        vsContains.setDisplay(concept.getName());

        if (passesTextFilter(vsContains, textFilter)) {
          compList.add(vsContains);
        }
      }
    }

    logger.debug(
        "Applying filter: {} {} {} on {}",
        filter.getProperty(),
        filter.getOp(),
        filter.getValue(),
        system);

    return compList;
  }

  /**
   * Process descendents.
   *
   * @param system the system
   * @param filter the filter
   * @param selectedTerminology the selected terminology
   * @param textFilter the text filter
   * @param activeOnly the active only
   * @param includeParam the include param
   * @param compList the comp list
   * @return the list
   */
  private List<ValueSetExpansionContainsComponent> processDescendents(
      String system,
      ValueSet.ConceptSetFilterComponent filter,
      Terminology selectedTerminology,
      String textFilter,
      boolean activeOnly,
      IncludeParam includeParam,
      List<ValueSetExpansionContainsComponent> compList) {
    Optional<Concept> conceptOpt =
        osQueryService.getConcept(filter.getValue(), selectedTerminology, includeParam);
    if (!conceptOpt.isPresent()) {
      return compList;
    }
    Concept concept = conceptOpt.get();
    if (!concept.getDescendants().isEmpty()) {
      for (Concept desc : concept.getDescendants()) {
        if (activeOnly && desc.getActive() != null && !desc.getActive()) {
          continue;
        }

        final ValueSet.ValueSetExpansionContainsComponent vsContains =
            new ValueSet.ValueSetExpansionContainsComponent();
        vsContains.setSystem(system);
        vsContains.setCode(desc.getCode());
        vsContains.setDisplay(desc.getName());

        if (passesTextFilter(vsContains, textFilter)) {
          // check for leaf requirement
          if (!"descendent-leaf".equals(filter.getOp().toCode())
              || ("descendent-leaf".equals(filter.getOp().toCode()) && desc.getLeaf())) {
            compList.add(vsContains);
          }
        }
      }
    } else if (!concept.getChildren().isEmpty()) {
      for (Concept desc : concept.getChildren()) {
        if (activeOnly && desc.getActive() != null && !desc.getActive()) {
          continue;
        }

        final ValueSet.ValueSetExpansionContainsComponent vsContains =
            new ValueSet.ValueSetExpansionContainsComponent();
        vsContains.setSystem(system);
        vsContains.setCode(desc.getCode());
        vsContains.setDisplay(desc.getName());

        if (passesTextFilter(vsContains, textFilter)) {
          compList.add(vsContains);
        }
      }
    }
    return compList;
  }

  /**
   * Expand referenced value set.
   *
   * @param valueSetUrl the value set url
   * @param textFilter the text filter
   * @param activeOnly the active only
   * @param includeDesignations the include designations
   * @param includeDefinitions the include definitions
   * @return the list
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> expandReferencedValueSet(
      UriType valueSetUrl,
      String textFilter,
      boolean activeOnly,
      boolean includeDesignations,
      boolean includeDefinitions)
      throws Exception {

    logger.debug("Expanding referenced ValueSet: {}", valueSetUrl);

    try {
      // Find the referenced ValueSet by URL
      final List<ValueSet> vsList = findPossibleValueSets(null, null, valueSetUrl, null);

      // Check if ValueSet exists
      if (vsList == null || vsList.isEmpty()) {
        logger.warn("Referenced ValueSet not found: {}", valueSetUrl);
        InvalidRequestException exception =
            new InvalidRequestException("Referenced ValueSet not found: " + valueSetUrl);
        OperationOutcome oo = new OperationOutcome();
        OperationOutcome.OperationOutcomeIssueComponent issue = oo.addIssue();
        issue.setCode(OperationOutcome.IssueType.NOTFOUND);
        issue.setSeverity(OperationOutcome.IssueSeverity.ERROR);
        issue.setDiagnostics("Referenced ValueSet not found: " + valueSetUrl);
        exception.setOperationOutcome(oo);
        throw exception;
      }

      final ValueSet vs = vsList.get(0);
      List<Concept> subsetMembers = new ArrayList<Concept>();
      final ValueSet.ValueSetExpansionComponent vsExpansion =
          new ValueSet.ValueSetExpansionComponent();
      String system = "";
      if (valueSetUrl.getValue().contains("?fhir_vs=")) {
        system = "http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl";
        Optional<Concept> conceptOpt =
            osQueryService.getConcept(
                vs.getIdentifier().get(0).getValue(),
                termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true),
                new IncludeParam("inverseAssociations"));
        if (!conceptOpt.isPresent()) {
          logger.warn("Referenced concept not found: {}", vs.getIdentifier().get(0).getValue());
          return new ArrayList<>();
        }
        final List<Association> invAssoc = conceptOpt.get().getInverseAssociations();

        // Collect all related codes for batch fetching (performance optimization)
        List<String> relatedCodes =
            invAssoc.stream().map(Association::getRelatedCode).collect(Collectors.toList());

        // Batch fetch all concepts at once instead of individual queries
        // Include designations/definitions in the batch fetch to avoid additional N+1 queries
        if (!relatedCodes.isEmpty()) {
          IncludeParam includeParam = new IncludeParam("minimal");
          if (includeDesignations) {
            includeParam.setSynonyms(true);
          }
          if (includeDefinitions) {
            includeParam.setDefinitions(true);
          }

          List<Concept> members =
              osQueryService.getConcepts(
                  relatedCodes,
                  termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true),
                  includeParam);
          subsetMembers.addAll(members);
        }

      } else {
        final List<Terminology> terminologies = new ArrayList<>();
        terminologies.add(termUtils.getIndexedTerminology(vs.getTitle(), osQueryService, true));
        final SearchCriteria sc = new SearchCriteria();
        sc.setPageSize(1000);
        sc.setFromRecord(0);
        sc.setTerm(textFilter != null && !textFilter.isEmpty() ? textFilter : null);
        sc.setType("contains");
        sc.setTerminology(
            terminologies.stream().map(Terminology::getTerminology).collect(Collectors.toList()));
        ConceptResultList subsetMembersList = searchService.findConcepts(terminologies, sc);
        subsetMembers.addAll(subsetMembersList.getConcepts());

        system = valueSetUrl.getValue().replace("?fhir_vs", "");
      }

      vsExpansion.setTotal(subsetMembers.size());

      // Check if ValueSet has no content
      if (subsetMembers.isEmpty()) {
        logger.warn("Referenced ValueSet has no content: {}", valueSetUrl);
        InvalidRequestException exception =
            new InvalidRequestException("Referenced ValueSet has no content: " + valueSetUrl);
        OperationOutcome oo = new OperationOutcome();
        OperationOutcome.OperationOutcomeIssueComponent issue = oo.addIssue();
        issue.setCode(OperationOutcome.IssueType.NOTFOUND);
        issue.setSeverity(OperationOutcome.IssueSeverity.ERROR);
        issue.setDiagnostics("Referenced ValueSet has no content: " + valueSetUrl);
        exception.setOperationOutcome(oo);
        throw exception;
      }

      // Convert subset members to ValueSetExpansionContainsComponent
      List<ValueSetExpansionContainsComponent> referencedConcepts = new ArrayList<>();

      for (Concept member : subsetMembers) {
        if (activeOnly && !member.getActive()) {
          continue; // Skip inactive concepts if activeOnly is true
        }

        if (textFilter != null && !textFilter.isEmpty()) {
          // Apply text filter to concept name/display
          if (!member.getName().toLowerCase().contains(textFilter.toLowerCase())
              && !member.getCode().toLowerCase().contains(textFilter.toLowerCase())) {
            continue; // Skip concepts that don't match the filter
          }
        }

        ValueSetExpansionContainsComponent contains = new ValueSetExpansionContainsComponent();
        contains.setSystem(system);
        contains.setCode(member.getCode());
        contains.setDisplay(member.getName());

        // Add designations and definitions directly from the member concept (already fetched in
        // batch)
        // This avoids N+1 queries that would occur from calling addDesignationsAndDefinitions()
        if (includeDesignations && member.getSynonyms() != null) {
          for (Synonym term : member.getSynonyms()) {
            if (term.getTermType() != null && term.getName() != null) {
              ConceptReferenceDesignationComponent designation =
                  new ConceptReferenceDesignationComponent()
                      .setLanguage("en")
                      .setUse(new Coding(term.getUri(), term.getTermType(), term.getName()))
                      .setValue(term.getName());
              contains.addDesignation(designation);
            }
          }
        }

        if (includeDefinitions && member.getDefinitions() != null) {
          for (Definition def : member.getDefinitions()) {
            ConceptPropertyComponent property = new ConceptPropertyComponent();
            property.setCode("definition");
            property.setValue(new StringType(def.getDefinition()));
            contains.addProperty(property);
          }
        }

        referencedConcepts.add(contains);
      }

      logger.debug(
          "Expanded referenced ValueSet {} with {} subset members",
          valueSetUrl,
          referencedConcepts.size());
      return referencedConcepts;

    } catch (InvalidRequestException e) {
      // Re-throw InvalidRequestException (including not-found and too-costly errors) without
      // wrapping
      throw e;
    } catch (Exception e) {
      logger.error("Error expanding referenced ValueSet: {}", valueSetUrl, e);
      throw new Exception(
          "Failed to expand referenced ValueSet: " + valueSetUrl + ". " + e.getMessage());
    }
  }

  // Utility methods

  /**
   * Passes text filter.
   *
   * @param contains the contains
   * @param textFilter the text filter
   * @return true, if successful
   */
  private boolean passesTextFilter(ValueSetExpansionContainsComponent contains, String textFilter) {
    if (textFilter == null || textFilter.trim().isEmpty()) {
      return true;
    }

    String lowerFilter = textFilter.toLowerCase();
    return (contains.getCode() != null && contains.getCode().toLowerCase().contains(lowerFilter))
        || (contains.getDisplay() != null
            && contains.getDisplay().toLowerCase().contains(lowerFilter));
  }

  /**
   * Returns the indexed terminology for a FHIR system URI. When a version is requested and that
   * version is loaded, returns it; otherwise returns the first terminology with the URI, so
   * requests without a version, or with a version that isn't loaded, behave as before.
   *
   * @param system the FHIR system URI
   * @param version the requested version, or null or empty for none
   * @return the terminology, or null if no terminology has the URI
   * @throws Exception the exception
   */
  private Terminology getTerminologyForSystem(final String system, final String version)
      throws Exception {
    final List<Terminology> terminologiesForSystem =
        termUtils.getIndexedTerminologies(osQueryService).stream()
            .filter(term -> term.getMetadata().getFhirUri().equals(system))
            .toList();
    final boolean isVersionRequested = version != null && !version.isEmpty();
    if (isVersionRequested) {
      final Optional<Terminology> requestedVersion =
          terminologiesForSystem.stream()
              .filter(term -> version.equals(term.getVersion()))
              .findFirst();
      if (requestedVersion.isPresent()) {
        return requestedVersion.get();
      }
    }

    return terminologiesForSystem.stream().findFirst().orElse(null);
  }

  /**
   * Passes version.
   *
   * @param contains the contains
   * @param version the version
   * @return true, if successful
   * @throws Exception the exception
   */
  private boolean passesVersion(ValueSetExpansionContainsComponent contains, String version)
      throws Exception {

    if (version == null || version.isEmpty()) {
      return true;
    }

    Terminology selectedTerminology = getTerminologyForSystem(contains.getSystem(), version);

    if (selectedTerminology == null) {
      logger.warn("No terminology found for system: {}", contains.getSystem());
      return false; // Filter out concepts from unknown systems
    }

    // OPTIMIZATION: Check if requested version matches current terminology version
    String currentTerminologyVersion = selectedTerminology.getVersion();
    if (currentTerminologyVersion != null) {
      // If requested version matches current terminology version, accept all concepts
      if (version.equals(currentTerminologyVersion)) {
        return true;
      }

      // If requested version is older than current terminology version,
      // and this server only maintains current version, reject all concepts
      if (version.compareTo(currentTerminologyVersion) < 0) {
        logger.debug(
            "Rejecting concept {} - requested version {} is older than current {}",
            contains.getCode(),
            version,
            currentTerminologyVersion);
        return false;
      }
    }

    // Fallback to individual concept version check (for edge cases)
    Optional<Concept> conceptOpt =
        osQueryService.getConcept(
            contains.getCode(), selectedTerminology, new IncludeParam("minimal"));

    if (!conceptOpt.isPresent()) {
      logger.warn(
          "Concept not found during version filter: {}#{}",
          contains.getSystem(),
          contains.getCode());
      return false; // Filter out non-existent concepts
    }

    Concept concept = conceptOpt.get();
    String conceptVersion = concept.getVersion();

    // Compare concept version with requested version
    return conceptVersion != null && version.compareTo(conceptVersion) <= 0;
  }

  /**
   * Apply version filtering with optimization for bulk operations.
   *
   * @param concepts the concepts to filter
   * @param system the terminology system
   * @param version the requested version
   * @return filtered concepts
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> applyVersionFilterOptimized(
      List<ValueSetExpansionContainsComponent> concepts, String system, String version)
      throws Exception {

    if (version == null || version.isEmpty() || concepts.isEmpty()) {
      return concepts;
    }

    Terminology selectedTerminology = getTerminologyForSystem(system, version);

    if (selectedTerminology == null) {
      logger.warn("No terminology found for system: {} - rejecting all concepts", system);
      return new ArrayList<>(); // Filter out all concepts from unknown systems
    }

    // OPTIMIZATION: Check terminology version first
    String currentTerminologyVersion = selectedTerminology.getVersion();
    if (currentTerminologyVersion != null) {
      // If requested version matches current terminology version, accept all concepts
      if (version.equals(currentTerminologyVersion)) {
        logger.debug(
            "Version match: accepting all {} concepts for version {}", concepts.size(), version);
        return concepts;
      }

      // If requested version is older than current terminology version,
      // and this server only maintains current version, reject all concepts
      if (version.compareTo(currentTerminologyVersion) < 0) {
        logger.debug(
            "Version mismatch: rejecting all {} concepts - requested {} vs current {}",
            concepts.size(),
            version,
            currentTerminologyVersion);
        return new ArrayList<>(); // Return empty list for old versions
      }
    }

    // Fallback to individual concept filtering (should rarely be needed)
    logger.debug("Applying individual version filtering to {} concepts", concepts.size());
    return concepts.stream()
        .filter(
            concept -> {
              try {
                return passesVersion(concept, version);
              } catch (Exception e) {
                logger.warn(
                    "Error applying version filter to concept {}: {}",
                    concept.getCode(),
                    e.getMessage());
                return false;
              }
            })
        .collect(Collectors.toList());
  }

  /**
   * Filter out excluded concepts.
   *
   * @param allConcepts the all concepts
   * @param excludedConcepts the excluded concepts
   * @return the list
   */
  private List<ValueSetExpansionContainsComponent> filterOutExcludedConcepts(
      List<ValueSetExpansionContainsComponent> allConcepts,
      List<ValueSetExpansionContainsComponent> excludedConcepts) {

    Set<String> excludeSet =
        excludedConcepts.stream()
            .map(c -> c.getSystem() + "|" + c.getCode())
            .collect(Collectors.toSet());

    return allConcepts.stream()
        .filter(concept -> !excludeSet.contains(concept.getSystem() + "|" + concept.getCode()))
        .collect(Collectors.toList());
  }

  /**
   * Deduplicate and sort.
   *
   * @param concepts the concepts
   * @return the list
   */
  private List<ValueSetExpansionContainsComponent> deduplicateAndSort(
      List<ValueSetExpansionContainsComponent> concepts) {

    Map<String, ValueSetExpansionContainsComponent> uniqueConcepts = new LinkedHashMap<>();

    for (ValueSetExpansionContainsComponent concept : concepts) {
      String key = concept.getSystem() + "|" + concept.getCode();
      if (!uniqueConcepts.containsKey(key)) {
        uniqueConcepts.put(key, concept);
      }
    }

    return uniqueConcepts.values().stream()
        .sorted(
            (a, b) -> {
              int systemCompare = a.getSystem().compareTo(b.getSystem());
              if (systemCompare != 0) {
                return systemCompare;
              }
              return a.getCode().compareTo(b.getCode());
            })
        .collect(Collectors.toList());
  }

  /**
   * Apply pagination.
   *
   * @param concepts the concepts
   * @param startIndex the start index
   * @param maxResults the max results
   * @return the list
   */
  private List<ValueSetExpansionContainsComponent> applyPagination(
      List<ValueSetExpansionContainsComponent> concepts, int startIndex, int maxResults) {

    int endIndex = Math.min(startIndex + maxResults, concepts.size());
    if (startIndex >= concepts.size()) {
      return new ArrayList<>();
    }

    return concepts.subList(startIndex, endIndex);
  }

  /**
   * Add expansion parameters to the expansion component.
   *
   * @param expansion the expansion component
   * @param filter the filter parameter
   * @param count the count parameter
   * @param offset the offset parameter
   * @param includeDesignations the includeDesignations parameter
   * @param includeDefinition the includeDefinition parameter
   * @param activeOnly the activeOnly parameter
   * @param propertyNames the property names set
   */
  private void addExpansionParameters(
      ValueSet.ValueSetExpansionComponent expansion,
      String filter,
      Integer count,
      Integer offset,
      Boolean includeDesignations,
      Boolean includeDefinition,
      Boolean activeOnly,
      Set<String> propertyNames) {

    ValueSetExpansionParameterComponent vsParameter;

    if (filter != null && !filter.trim().isEmpty()) {
      vsParameter = new ValueSetExpansionParameterComponent();
      vsParameter.setName("filter");
      vsParameter.setValue(new StringType(filter));
      expansion.addParameter(vsParameter);
    }

    if (count != null) {
      vsParameter = new ValueSetExpansionParameterComponent();
      vsParameter.setName("count");
      vsParameter.setValue(new IntegerType(count));
      expansion.addParameter(vsParameter);
    }

    if (offset != null && offset > 0) {
      vsParameter = new ValueSetExpansionParameterComponent();
      vsParameter.setName("offset");
      vsParameter.setValue(new IntegerType(offset));
      expansion.addParameter(vsParameter);
    }

    if (includeDefinition != null) {
      vsParameter = new ValueSetExpansionParameterComponent();
      vsParameter.setName("includeDefinition");
      vsParameter.setValue(new BooleanType(includeDefinition));
      expansion.addParameter(vsParameter);
    }

    if (includeDesignations != null) {
      vsParameter = new ValueSetExpansionParameterComponent();
      vsParameter.setName("includeDesignations");
      vsParameter.setValue(new BooleanType(includeDesignations));
      expansion.addParameter(vsParameter);
    }

    if (activeOnly != null) {
      vsParameter = new ValueSetExpansionParameterComponent();
      vsParameter.setName("activeOnly");
      vsParameter.setValue(new BooleanType(activeOnly));
      expansion.addParameter(vsParameter);
    }

    if (propertyNames != null && !propertyNames.isEmpty()) {
      for (String propertyName : propertyNames) {
        vsParameter = new ValueSetExpansionParameterComponent();
        vsParameter.setName("property");
        vsParameter.setValue(new StringType(propertyName));
        expansion.addParameter(vsParameter);
      }
    }
  }

  /**
   * Check if a pre-fetched concept has property value. The concept must already have been fetched
   * with the "properties" include (e.g. via a batch {@code getConceptsAsMap} call) -- this method
   * makes no OpenSearch calls itself.
   *
   * @param concept the already-fetched concept, or null if not found
   * @param propertyName the property name
   * @param propertyValue the property value
   * @return true if concept has the property with matching value
   */
  private boolean conceptHasPropertyValue(
      Concept concept, String propertyName, String propertyValue) {

    if (concept == null || concept.getProperties() == null || concept.getProperties().isEmpty()) {
      return false;
    }

    // Check if any property matches the specified name and value
    return concept.getProperties().stream()
        .anyMatch(
            prop -> propertyName.equals(prop.getType()) && propertyValue.equals(prop.getValue()));
  }

  /**
   * Returns the concepts in the first list whose code is also in the second, in the first list's
   * order: the concepts both filters found.
   *
   * @param concepts the concepts found so far
   * @param otherConcepts the concepts another filter found
   * @return the concepts in both
   */
  private static List<ValueSetExpansionContainsComponent> getSharedConcepts(
      final List<ValueSetExpansionContainsComponent> concepts,
      final List<ValueSetExpansionContainsComponent> otherConcepts) {
    final Set<String> otherCodes =
        otherConcepts.stream()
            .map(ValueSetExpansionContainsComponent::getCode)
            .collect(Collectors.toSet());

    return concepts.stream().filter(concept -> otherCodes.contains(concept.getCode())).toList();
  }

  /**
   * Returns whether a filter is {@code child = X} or {@code parent = X}, which match on a concept's
   * hierarchy rather than its stored properties.
   *
   * @param filter the filter
   * @return true for a child or parent equality filter
   */
  private boolean getIsRelativeFilter(final ValueSet.ConceptSetFilterComponent filter) {
    final boolean isEquals = "=".equals(filter.getOp().toCode());

    return isEquals && RELATIVE_PROPERTIES.contains(filter.getProperty());
  }

  /**
   * Returns the concepts a {@code child = X} or {@code parent = X} filter matches, looked up from
   * X: X's parents for {@code child = X}, X's children for {@code parent = X}.
   *
   * @param include the include the filter belongs to
   * @param filter the child or parent filter
   * @param textFilter the text filter, or null
   * @param activeOnly whether to keep only active concepts
   * @return the matching concepts, empty if X isn't found
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> fetchRelativeFilterConcepts(
      final ValueSet.ConceptSetComponent include,
      final ValueSet.ConceptSetFilterComponent filter,
      final String textFilter,
      final boolean activeOnly)
      throws Exception {
    final Terminology terminology =
        getTerminologyForSystem(include.getSystem(), include.getVersion());
    final boolean isLoadedSystem = terminology != null;
    if (!isLoadedSystem) {
      logger.warn("No terminology found for system: {}", include.getSystem());
      return List.of();
    }

    final boolean isParentsOfTarget = CHILD_PROPERTY.equals(filter.getProperty());
    final Optional<Concept> target =
        osQueryService.getConcept(
            filter.getValue().trim(),
            terminology,
            new IncludeParam(isParentsOfTarget ? "parents" : "children"));
    if (target.isEmpty()) {
      return List.of();
    }

    final List<Concept> relatives =
        isParentsOfTarget ? target.get().getParents() : target.get().getChildren();
    final List<String> relativeCodes =
        relatives == null ? List.of() : relatives.stream().map(Concept::getCode).toList();
    final Map<String, Concept> fetchedRelatives =
        osQueryService.getConceptsAsMap(relativeCodes, terminology, new IncludeParam("minimal"));
    final List<ValueSetExpansionContainsComponent> matches = new ArrayList<>();
    for (final String code : relativeCodes) {
      final Concept relative = fetchedRelatives.get(code);
      final boolean isMissing = relative == null;
      if (isMissing) {
        continue;
      }

      final boolean isInactive = activeOnly && !Boolean.TRUE.equals(relative.getActive());
      if (isInactive) {
        continue;
      }

      final ValueSetExpansionContainsComponent contains = new ValueSetExpansionContainsComponent();
      contains.setSystem(include.getSystem());
      contains.setCode(code);
      contains.setDisplay(relative.getName());
      if (passesTextFilter(contains, textFilter)) {
        matches.add(contains);
      }
    }

    return matches;
  }

  /**
   * Returns whether a pre-fetched concept has X as a child ({@code child = X}) or as a parent
   * ({@code parent = X}). The concept must have been fetched with parents and children.
   *
   * @param concept the already-fetched concept, or null if not found
   * @param property {@code child} or {@code parent}
   * @param code X
   * @return true if X is one of the concept's children or parents
   */
  private static boolean conceptHasRelative(
      final Concept concept, final String property, final String code) {
    if (concept == null) {
      return false;
    }

    final List<Concept> relatives =
        CHILD_PROPERTY.equals(property) ? concept.getChildren() : concept.getParents();

    return relatives != null
        && relatives.stream().anyMatch(relative -> code.equals(relative.getCode()));
  }

  /**
   * Check if a pre-fetched concept has property. The concept must already have been fetched with
   * the "properties" include (e.g. via a batch {@code getConceptsAsMap} call) -- this method makes
   * no OpenSearch calls itself.
   *
   * @param concept the already-fetched concept, or null if not found
   * @param propertyName the property name
   * @param shouldExist true if property should exist, false if it should not exist
   * @return true if the existence condition is met
   */
  private boolean conceptHasProperty(Concept concept, String propertyName, boolean shouldExist) {

    // No concept or no properties at all => property doesn't exist
    boolean hasProperty =
        concept != null
            && concept.getProperties() != null
            && concept.getProperties().stream()
                .anyMatch(
                    prop ->
                        propertyName.equals(prop.getType())
                            && prop.getValue() != null
                            && !prop.getValue().toString().trim().isEmpty());

    return hasProperty == shouldExist;
  }

  /**
   * Apply exclusion filter to concept list.
   *
   * @param concepts the concepts to filter
   * @param filter the exclusion filter
   * @param terminology the terminology
   * @return filtered list of concepts with exclusions applied
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> applyExclusionFilter(
      List<ValueSetExpansionContainsComponent> concepts,
      ValueSet.ConceptSetFilterComponent filter,
      Terminology terminology)
      throws Exception {

    List<ValueSetExpansionContainsComponent> filteredConcepts = new ArrayList<>();
    String operation = filter.getOp().toCode();
    String value = filter.getValue().trim();

    for (ValueSetExpansionContainsComponent concept : concepts) {
      boolean shouldExclude = false;

      try {
        if ("not-in".equals(operation)) {
          shouldExclude = conceptIsInList(concept.getCode(), value);
        } else if ("is-not-a".equals(operation)) {
          shouldExclude = conceptIsA(concept.getCode(), value, terminology);
        }
      } catch (Exception e) {
        logger.warn(
            "Error checking exclusion filter '{}' {} '{}' for concept {}: {}",
            filter.getProperty(),
            operation,
            value,
            concept.getCode(),
            e.getMessage());
      }

      // Include concept if it should NOT be excluded
      if (!shouldExclude) {
        filteredConcepts.add(concept);
      }
    }

    logger.info(
        "Exclusion filter '{}' {} '{}' filtered {} concepts to {} matches",
        filter.getProperty(),
        operation,
        value,
        concepts.size(),
        filteredConcepts.size());

    return filteredConcepts;
  }

  /**
   * Check if concept code is in the comma-separated list.
   *
   * @param conceptCode the concept code
   * @param codeList comma-separated list of codes
   * @return true if concept is in the list
   */
  private boolean conceptIsInList(String conceptCode, String codeList) {
    String[] codes = codeList.split(",");
    for (String code : codes) {
      if (conceptCode.equals(code.trim())) {
        return true;
      }
    }
    return false;
  }

  /**
   * Check if concept has is-a relationship with the specified concept.
   *
   * @param conceptCode the concept code to check
   * @param parentCode the parent concept code
   * @param terminology the terminology
   * @return true if concept is-a descendant of parent
   * @throws Exception the exception
   */
  private boolean conceptIsA(String conceptCode, String parentCode, Terminology terminology)
      throws Exception {
    // Check if conceptCode is the same as parentCode (concept is-a itself)
    if (conceptCode.equals(parentCode)) {
      return true;
    }

    // Get all descendants of the parent concept
    List<Concept> descendants = osQueryService.getDescendants(parentCode, terminology);

    // Check if conceptCode is among the descendants
    return descendants.stream().anyMatch(descendant -> conceptCode.equals(descendant.getCode()));
  }

  /**
   * Apply property filter to expansion contains list.
   *
   * @param concepts the expansion contains list
   * @param filter the filter
   * @param terminology the terminology
   * @return filtered expansion contains list
   * @throws Exception the exception
   */
  private List<ValueSetExpansionContainsComponent> applyPropertyFilterToConcepts(
      List<ValueSetExpansionContainsComponent> concepts,
      ValueSet.ConceptSetFilterComponent filter,
      Terminology terminology)
      throws Exception {

    List<ValueSetExpansionContainsComponent> filteredConcepts = new ArrayList<>();
    String propertyName = filter.getProperty();
    String operation = filter.getOp().toCode();
    String value = filter.getValue();

    // Batch fetch properties for every candidate once, instead of one getConcept call per
    // candidate (was O(n) round trips). A child or parent filter needs parents and children.
    final boolean isRelativeFilter = getIsRelativeFilter(filter);
    final Map<String, Concept> propertyLookup =
        osQueryService.getConceptsAsMap(
            concepts.stream()
                .map(ValueSetExpansionContainsComponent::getCode)
                .collect(Collectors.toList()),
            terminology,
            new IncludeParam(isRelativeFilter ? "parents,children" : "properties"));

    for (ValueSetExpansionContainsComponent expansionConcept : concepts) {
      boolean shouldInclude = false;

      try {
        final Concept fetched = propertyLookup.get(expansionConcept.getCode());
        if (isRelativeFilter) {
          shouldInclude = conceptHasRelative(fetched, propertyName, value.trim());
        } else if ("=".equals(operation)) {
          shouldInclude = conceptHasPropertyValue(fetched, propertyName, value.trim());
        } else if ("exists".equals(operation)) {
          boolean shouldExist = "true".equalsIgnoreCase(value.trim());
          shouldInclude = conceptHasProperty(fetched, propertyName, shouldExist);
        }
      } catch (Exception e) {
        logger.warn(
            "Error checking property filter '{}' {} '{}' for concept {}: {}",
            propertyName,
            operation,
            value,
            expansionConcept.getCode(),
            e.getMessage());
      }

      if (shouldInclude) {
        filteredConcepts.add(expansionConcept);
      }
    }

    logger.info(
        "Property filter '{}' {} '{}' filtered {} concepts to {} matches",
        propertyName,
        operation,
        value,
        concepts.size(),
        filteredConcepts.size());

    return filteredConcepts;
  }

  /**
   * Generate expansion id.
   *
   * @return the string
   */
  private String generateExpansionId() {
    return "expansion-"
        + System.currentTimeMillis()
        + "-"
        + UUID.randomUUID().toString().substring(0, 8);
  }

  /**
   * Apply sorting to the list of ValueSets if requested.
   *
   * @param list the list to sort
   * @param sort the sort parameter
   */
  private void applySorting(final List<ValueSet> list, final StringParam sort) {
    if (sort == null || sort.getValue() == null || sort.getValue().trim().isEmpty()) {
      return;
    }

    try {
      final String sortValue = sort.getValue().trim();
      final boolean descending = sortValue.startsWith("-");
      final String field = descending ? sortValue.substring(1) : sortValue;

      // Validate supported fields
      final List<String> supportedFields =
          Arrays.asList("name", "title", "publisher", "date", "url");
      if (!supportedFields.contains(field)) {
        throw FhirUtilityR5.exception(
            "Unsupported sort field: "
                + field
                + ". Supported fields: "
                + String.join(", ", supportedFields),
            IssueType.INVALID,
            400);
      }

      final Comparator<ValueSet> comparator = getValueSetComparator(field);
      if (descending) {
        Collections.sort(list, comparator.reversed());
      } else {
        Collections.sort(list, comparator);
      }
    } catch (final FHIRServerResponseException e) {
      throw e;
    } catch (final Exception e) {
      throw FhirUtilityR5.exception(
          "Error processing sort parameter: " + e.getMessage(), IssueType.INVALID, 400);
    }
  }

  /**
   * Get comparator for ValueSet sorting.
   *
   * @param field the field to sort by
   * @return the comparator
   */
  private Comparator<ValueSet> getValueSetComparator(final String field) {
    switch (field) {
      case "name":
        return Comparator.comparing(
            vs -> vs.getName() != null ? vs.getName().toLowerCase() : "",
            Comparator.nullsLast(String::compareTo));
      case "title":
        return Comparator.comparing(
            vs -> vs.getTitle() != null ? vs.getTitle().toLowerCase() : "",
            Comparator.nullsLast(String::compareTo));
      case "publisher":
        return Comparator.comparing(
            vs -> vs.getPublisher() != null ? vs.getPublisher().toLowerCase() : "",
            Comparator.nullsLast(String::compareTo));
      case "date":
        return Comparator.comparing(ValueSet::getDate, Comparator.nullsLast(Date::compareTo));
      case "url":
        return Comparator.comparing(
            vs -> vs.getUrl() != null ? vs.getUrl().toLowerCase() : "",
            Comparator.nullsLast(String::compareTo));
      default:
        throw new IllegalArgumentException("Unsupported sort field: " + field);
    }
  }
}
