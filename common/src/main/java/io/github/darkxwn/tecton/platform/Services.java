package io.github.darkxwn.tecton.platform;

import io.github.darkxwn.tecton.Constants;
import io.github.darkxwn.tecton.platform.services.IAccessoryHelper;
import io.github.darkxwn.tecton.platform.services.IPlatformHelper;
import java.util.ServiceLoader;

/**
 * Loads loader-specific service implementations via Java {@link ServiceLoader}.
 */
public final class Services {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final IAccessoryHelper ACCESSORIES = load(IAccessoryHelper.class);

    private Services() {
    }

    public static <T> T load(Class<T> clazz) {
        T loadedService = ServiceLoader.load(clazz)
                .findFirst()
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
        Constants.LOG.debug("Loaded {} for service {}", loadedService, clazz);
        return loadedService;
    }
}
