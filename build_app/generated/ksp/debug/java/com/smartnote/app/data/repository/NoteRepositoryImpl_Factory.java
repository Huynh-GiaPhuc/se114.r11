package com.smartnote.app.data.repository;

import com.smartnote.app.data.local.dao.AttachmentDao;
import com.smartnote.app.data.local.dao.CategoryDao;
import com.smartnote.app.data.local.dao.NoteDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class NoteRepositoryImpl_Factory implements Factory<NoteRepositoryImpl> {
  private final Provider<NoteDao> noteDaoProvider;

  private final Provider<CategoryDao> categoryDaoProvider;

  private final Provider<AttachmentDao> attachmentDaoProvider;

  public NoteRepositoryImpl_Factory(Provider<NoteDao> noteDaoProvider,
      Provider<CategoryDao> categoryDaoProvider, Provider<AttachmentDao> attachmentDaoProvider) {
    this.noteDaoProvider = noteDaoProvider;
    this.categoryDaoProvider = categoryDaoProvider;
    this.attachmentDaoProvider = attachmentDaoProvider;
  }

  @Override
  public NoteRepositoryImpl get() {
    return newInstance(noteDaoProvider.get(), categoryDaoProvider.get(), attachmentDaoProvider.get());
  }

  public static NoteRepositoryImpl_Factory create(Provider<NoteDao> noteDaoProvider,
      Provider<CategoryDao> categoryDaoProvider, Provider<AttachmentDao> attachmentDaoProvider) {
    return new NoteRepositoryImpl_Factory(noteDaoProvider, categoryDaoProvider, attachmentDaoProvider);
  }

  public static NoteRepositoryImpl newInstance(NoteDao noteDao, CategoryDao categoryDao,
      AttachmentDao attachmentDao) {
    return new NoteRepositoryImpl(noteDao, categoryDao, attachmentDao);
  }
}
