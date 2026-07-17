package com.daino.app.home.service;

import com.daino.app.home.domain.HomeQueryRepository;
import com.daino.app.home.domain.HomeQueryRepository.HomeSnapshot;
import com.daino.app.user.domain.account.UserAccount;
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
