package com.motokredit.master.coa.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record UpdateCoaWarnaRequest(@NotEmpty @Valid List<UpdateCoaWarnaItemRequest> items) {}
