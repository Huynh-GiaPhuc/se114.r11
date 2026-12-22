package com.smartnote.app.di;

import android.content.Context;
import com.smartnote.app.data.local.database.SmartNoteDatabase;
import com.smartnote.app.security.CryptoManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class DatabaseModule_ProvideSmartNoteDatabaseFactory implements Factory<SmartNoteDatabase> {
  private final Provider<Context> contextProvider;

  private final Provider<CryptoManager> cryptoManagerProvider;

  public DatabaseModule_ProvideSmartNoteDatabaseFactory(Provider<Context> contextProvider,
      Provider<CryptoManager> cryptoManagerProvider) {
    this.contextProvider = contextProvider;
    this.cryptoManagerProvider = cryptoManagerProvider;
  }

  @Override
  public SmartNoteDatabase get() {
    return provideSmartNoteDatabase(contextProvider.get(), cryptoManagerProvider.get());
  }

  public static DatabaseModule_ProvideSmartNoteDatabaseFactory create(
      Provider<Context> contextProvider, Provider<CryptoManager> cryptoManagerProvider) {
    return new DatabaseModule_ProvideSmartNoteDatabaseFactory(contextProvider, cryptoManagerProvider);
  }

  public static SmartNoteDatabase provideSmartNoteDatabase(Context context,
      CryptoManager cryptoManager) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideSmartNoteDatabase(context, cryptoManager));
  }
}
