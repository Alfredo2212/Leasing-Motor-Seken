package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.domain.UserMenu;
import com.motokredit.access.repo.UserMenuRepository;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeUserPushItem;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeUserPushRequest;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgePushUserService {

  private static final Logger log = LoggerFactory.getLogger(EdgePushUserService.class);

  private final UserAccountRepository userAccountRepository;
  private final UserMenuRepository userMenuRepository;
  private final EdgePushUserClient client;
  private final ObjectMapper objectMapper;

  public EdgePushUserService(
      UserAccountRepository userAccountRepository,
      UserMenuRepository userMenuRepository,
      EdgePushUserClient client,
      ObjectMapper objectMapper) {
    this.userAccountRepository = userAccountRepository;
    this.userMenuRepository = userMenuRepository;
    this.client = client;
    this.objectMapper = objectMapper;
  }

  @Transactional(readOnly = true)
  public String pushAll(EdgeConnectionSettings settings) throws Exception {
    EdgeHttpResult health = client.getCoreHealth(settings.getBaseUrl(), settings.getApiKey());
    if (!health.ok()) {
      throw new IllegalStateException(
          "Health Edge gagal — " + EdgePushUserClient.describeFailure(health));
    }

    List<EdgeUserPushItem> items = new ArrayList<>();
    for (UserAccount user : userAccountRepository.findAll()) {
      items.add(toItem(user));
    }

    String json = objectMapper.writeValueAsString(new EdgeUserPushRequest(items));
    EdgeHttpResult result = client.pushUsers(settings.getBaseUrl(), settings.getApiKey(), json);
    if (!result.ok()) {
      throw new IllegalStateException(
          "Push user gagal — " + EdgePushUserClient.describeFailure(result));
    }
    log.info("Push user Edge selesai: {} user", items.size());
    return "Push user Edge OK (" + items.size() + " user).";
  }

  private EdgeUserPushItem toItem(UserAccount user) {
    List<String> edgeMenus =
        userMenuRepository.findByUserId(user.getId()).stream()
            .map(UserMenu::getMenuCode)
            .filter(MenuCodes::isEdgeAssignable)
            .sorted()
            .toList();
    boolean accountActive = user.getAccountStatus() == AccountStatus.ACTIVE;
    return new EdgeUserPushItem(
        user.getId(),
        user.getUsername(),
        user.getPasswordHash(),
        user.getFullName(),
        user.getJabatan(),
        user.getRoleLabel(),
        user.isAksesEdge(),
        accountActive,
        edgeMenus,
        null, // home_branch meta — cabang multi menyusul
        user.getFaceResetToken(),
        user.getUpdatedAt());
  }
}
