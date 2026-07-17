package com.daino.app.application.home;

import com.daino.app.application.home.HomeQueryRepository.HomeSnapshot;
import com.daino.app.domain.user.UserAccount;
import org.springframework.stereotype.Service;

@Service
public class HomeQueryService {

  private final HomeQueryRepository queries;

  public HomeQueryService(HomeQueryRepository queries) {
    this.queries = queries;
  }

  public HomeSnapshot homeFor(UserAccount user) {
    return queries.load(user);
  }
}
