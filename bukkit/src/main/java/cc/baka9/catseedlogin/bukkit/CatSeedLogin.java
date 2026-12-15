package cc.baka9.catseedlogin.bukkit;

import cc.baka9.catseedlogin.bukkit.bootstrap.CatSeedLoginBootstrap;
import org.bukkit.plugin.java.JavaPlugin;

/** 插件入口：生命周期委托给组合根装配器 CatSeedLoginBootstrap。 */
public class CatSeedLogin extends JavaPlugin {
  private final CatSeedLoginBootstrap bootstrap = new CatSeedLoginBootstrap(this);

  @Override
  public void onEnable() {
    bootstrap.enable();
  }

  @Override
  public void onDisable() {
    bootstrap.disable();
  }
}
