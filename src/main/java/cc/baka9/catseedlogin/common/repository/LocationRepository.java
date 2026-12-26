package cc.baka9.catseedlogin.common.repository;

/** 玩家离线位置的读写边界。 */
public interface LocationRepository {
  void updateLocation(String name, String location);

  String findLocation(String name);
}
