package com.xentrix.hq.web.dto;

import com.xentrix.hq.service.HqBranchSeatRules;
import java.util.List;

public record HqBranchSeatResponse(List<HqBranchSeatRules.SeatOption> seats) {}
