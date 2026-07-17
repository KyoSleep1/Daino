package com.daino.app.home.service;

import com.daino.app.home.db.HomeQueryRepository;
import com.daino.app.home.db.HomeQueryRepository.HomeSnapshot;
import com.daino.app.user.domain.UserAccount;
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
