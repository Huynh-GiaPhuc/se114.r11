package com.smartnote.app.security;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast"
})
public final class SecurityManager_Factory implements Factory<SecurityManager> {
  private final Provider<Context> contextProvider;

  private final Provider<CryptoManager> cryptoManagerProvider;

  public SecurityManager_Factory(Provider<Context> contextProvider,
      Provider<CryptoManager> cryptoManagerProvider) {
    this.contextProvider = contextProvider;
    this.cryptoManagerProvider = cryptoManagerProvider;
  }

  @Override
  public SecurityManager get() {
    return newInstance(contextProvider.get(), cryptoManagerProvider.get());
  }

  public static SecurityManager_Factory create(Provider<Context> contextProvider,
      Provider<CryptoManager> cryptoManagerProvider) {
    return new SecurityManager_Factory(contextProvider, cryptoManagerProvider);
  }

  public static SecurityManager newInstance(Context context, CryptoManager cryptoManager) {
    return new SecurityManager(context, cryptoManager);
  }
}
