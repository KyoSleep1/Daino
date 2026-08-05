package com.daino.app.home.domain;

import com.daino.app.user.domain.account.UserAccount;
import java.util.List;

public interface HomeQueryRepository {

  HomeSnapshot load(UserAccount user);

  record HomeItem(String title, String subtitle, String meta) {

  }

  record HomeSnapshot(String heading, String description, String primaryTitle,
                      List<HomeItem> primaryItems, String secondaryTitle,
                      List<HomeItem> secondaryItems) {

  }
}
