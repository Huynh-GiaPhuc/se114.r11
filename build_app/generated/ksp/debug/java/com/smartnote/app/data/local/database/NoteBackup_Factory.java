package com.smartnote.app.data.local.database;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class NoteBackup_Factory implements Factory<NoteBackup> {
  private final Provider<Context> contextProvider;

  private final Provider<SmartNoteDatabase> databaseProvider;

  public NoteBackup_Factory(Provider<Context> contextProvider,
      Provider<SmartNoteDatabase> databaseProvider) {
    this.contextProvider = contextProvider;
    this.databaseProvider = databaseProvider;
  }

  @Override
  public NoteBackup get() {
    return newInstance(contextProvider.get(), databaseProvider.get());
  }

  public static NoteBackup_Factory create(Provider<Context> contextProvider,
      Provider<SmartNoteDatabase> databaseProvider) {
    return new NoteBackup_Factory(contextProvider, databaseProvider);
  }

  public static NoteBackup newInstance(Context context, SmartNoteDatabase database) {
    return new NoteBackup(context, database);
  }
}
