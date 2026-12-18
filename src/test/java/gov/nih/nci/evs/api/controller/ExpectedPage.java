package gov.nih.nci.evs.api.controller;

import java.util.List;

/** Literal expected page values supplied directly by the consuming endpoint test. */
record ExpectedPage(int fromRecord, int pageSize, long total, List<String> codes) {}
