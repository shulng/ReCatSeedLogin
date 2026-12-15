package cc.baka9.catseedlogin.bukkit.config;

/** 数据库相关配置的只读视图。 */
public interface DatabaseSettings {
  boolean isMySql();

  DatabaseConfig getDatabaseConfig();
}
