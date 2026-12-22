package com.smartnote.app;

import com.smartnote.app.data.local.database.NoteBackup;
import com.smartnote.app.domain.repository.CategoryRepository;
import com.smartnote.app.domain.repository.NoteRepository;
import com.smartnote.app.security.BiometricAuthManager;
import com.smartnote.app.security.CryptoManager;
import com.smartnote.app.security.SecurityManager;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@QualifierMetadata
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
public final class MainActivity_MembersInjector implements MembersInjector<MainActivity> {
  private final Provider<NoteRepository> notesProvider;

  private final Provider<CategoryRepository> categoriesProvider;

  private final Provider<SecurityManager> securityProvider;

  private final Provider<CryptoManager> cryptoProvider;

  private final Provider<BiometricAuthManager> biometricsProvider;

  private final Provider<NoteBackup> backupProvider;

  public MainActivity_MembersInjector(Provider<NoteRepository> notesProvider,
      Provider<CategoryRepository> categoriesProvider, Provider<SecurityManager> securityProvider,
      Provider<CryptoManager> cryptoProvider, Provider<BiometricAuthManager> biometricsProvider,
      Provider<NoteBackup> backupProvider) {
    this.notesProvider = notesProvider;
    this.categoriesProvider = categoriesProvider;
    this.securityProvider = securityProvider;
    this.cryptoProvider = cryptoProvider;
    this.biometricsProvider = biometricsProvider;
    this.backupProvider = backupProvider;
  }

  public static MembersInjector<MainActivity> create(Provider<NoteRepository> notesProvider,
      Provider<CategoryRepository> categoriesProvider, Provider<SecurityManager> securityProvider,
      Provider<CryptoManager> cryptoProvider, Provider<BiometricAuthManager> biometricsProvider,
      Provider<NoteBackup> backupProvider) {
    return new MainActivity_MembersInjector(notesProvider, categoriesProvider, securityProvider, cryptoProvider, biometricsProvider, backupProvider);
  }

  @Override
  public void injectMembers(MainActivity instance) {
    injectNotes(instance, notesProvider.get());
    injectCategories(instance, categoriesProvider.get());
    injectSecurity(instance, securityProvider.get());
    injectCrypto(instance, cryptoProvider.get());
    injectBiometrics(instance, biometricsProvider.get());
    injectBackup(instance, backupProvider.get());
  }

  @InjectedFieldSignature("com.smartnote.app.MainActivity.notes")
  public static void injectNotes(MainActivity instance, NoteRepository notes) {
    instance.notes = notes;
  }

  @InjectedFieldSignature("com.smartnote.app.MainActivity.categories")
  public static void injectCategories(MainActivity instance, CategoryRepository categories) {
    instance.categories = categories;
  }

  @InjectedFieldSignature("com.smartnote.app.MainActivity.security")
  public static void injectSecurity(MainActivity instance, SecurityManager security) {
    instance.security = security;
  }

  @InjectedFieldSignature("com.smartnote.app.MainActivity.crypto")
  public static void injectCrypto(MainActivity instance, CryptoManager crypto) {
    instance.crypto = crypto;
  }

  @InjectedFieldSignature("com.smartnote.app.MainActivity.biometrics")
  public static void injectBiometrics(MainActivity instance, BiometricAuthManager biometrics) {
    instance.biometrics = biometrics;
  }

  @InjectedFieldSignature("com.smartnote.app.MainActivity.backup")
  public static void injectBackup(MainActivity instance, NoteBackup backup) {
    instance.backup = backup;
  }
}
