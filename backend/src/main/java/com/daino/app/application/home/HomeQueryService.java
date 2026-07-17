package com.daino.app.application.home;

import org.springframework.stereotype.Service;

import com.daino.app.application.home.HomeQueryRepository.HomeSnapshot;
import com.daino.app.domain.user.UserAccount;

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
