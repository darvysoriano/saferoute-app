package mx.saferoute.app;

import android.app.Application;
import android.content.Context;
import androidx.test.runner.AndroidJUnitRunner;
import dagger.hilt.android.testing.HiltTestApplication;

/** Corre las pruebas instrumentadas con la aplicación de pruebas de Hilt. */
public final class HiltTestRunner extends AndroidJUnitRunner {

  @Override
  public Application newApplication(ClassLoader loader, String className, Context context)
      throws ClassNotFoundException, IllegalAccessException, InstantiationException {
    return super.newApplication(loader, HiltTestApplication.class.getName(), context);
  }
}
