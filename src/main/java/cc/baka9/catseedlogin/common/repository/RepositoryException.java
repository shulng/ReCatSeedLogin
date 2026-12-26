package cc.baka9.catseedlogin.common.repository;

/** 仓储层统一使用非受检异常，调用方无需感知 JDBC 细节。 */
public class RepositoryException extends RuntimeException {
  public RepositoryException(String message, Throwable cause) {
    super(message, cause);
  }

  public RepositoryException(String message) {
    super(message);
  }
}
