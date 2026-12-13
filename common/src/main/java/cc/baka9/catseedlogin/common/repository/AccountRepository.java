package cc.baka9.catseedlogin.common.repository;

import cc.baka9.catseedlogin.common.model.LoginPlayer;
import java.util.List;

/** 账号数据的读写边界。 */
public interface AccountRepository {
  void add(LoginPlayer player);

  void delete(String name);

  void update(LoginPlayer player);

  LoginPlayer find(String name);

  List<LoginPlayer> findAll();

  List<LoginPlayer> findByIp(String ip);
}
