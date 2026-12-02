package es.timeforge.modelo;

import es.timeforge.modelo.entidades.*;
import jakarta.validation.constraints.*;

public final class DatosEntrada {
    private DatosEntrada() {
    }

    public record Registro(@NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{3,40}") String username,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 10, max = 72) String password) {
    }

    public record Perfil(@NotBlank @Size(max = 80) String displayName, @NotBlank @Size(max = 8) String avatar,
            @Size(max = 250) String bio) {
    }

    public record DatosTarea(@NotBlank @Size(max = 150) String title, @Size(max = 2000) String description,
            @Pattern(regexp = "ESTUDIO|TRABAJO|PERSONAL") @NotNull String category,
            @Pattern(regexp = "ALTA|MEDIA|BAJA") @NotNull String priority,
            @Min(1) @Max(720) int estimatedMinutes) {
    }

    public record DatosObra(@NotBlank @Size(max = 150) String title, @NotNull TipoMedio type,
            @Size(max = 8000) String synopsis, @Size(max = 250) String genres,
            @Min(1) @Max(100000) int totalUnits, @Min(1) @Max(600) int minutesPerUnit, boolean quickSession) {
    }

    public record DatosProgreso(@NotNull EstadoProgreso state,
            @DecimalMin("0") @DecimalMax("100000") double currentUnits, @Min(0) @Max(10000) int volume,
            @Min(0) @Max(10000) int season, @Size(max = 150) String platform,
            @Size(max = 100) String saga, @Min(1) @Max(10000) Integer parteSaga,
            @Min(2) @Max(10000) Integer totalSaga, Boolean partidaRapida) {
        public DatosProgreso(EstadoProgreso state, double currentUnits, int volume, int season, String platform,
                String saga, Integer parteSaga, Integer totalSaga) {
            this(state, currentUnits, volume, season, platform, saga, parteSaga, totalSaga, null);
        }

        public DatosProgreso(EstadoProgreso state, double currentUnits, int volume, int season, String platform) {
            this(state, currentUnits, volume, season, platform, null, null, null, null);
        }
    }

    public record DatosDescanso(int minutes, Long friendId) {
    }

    public record SolicitudAmistad(@NotBlank @Size(max = 40) String username) {
    }

    public record Decision(boolean accept) {
    }

    public record RecargaMonedas(@NotNull @Min(1) @Max(Integer.MAX_VALUE)
            @Digits(integer = 10, fraction = 0) java.math.BigDecimal cantidad) {}

    public record AccionAdministrativa(
            @Pattern(regexp = "SUSPEND|REACTIVATE|DELETE") @NotNull String action) {
    }

    public record DatosImportacion(@Pattern(regexp = "JIKAN_ANIME|JIKAN_MANGA|ANILIST_ANIME|ANILIST_MANGA|CINE_SERIES|CINE_PELICULAS|STEAM|IGDB") @NotNull String source,
            @Min(1) long externalId) {
    }
}
