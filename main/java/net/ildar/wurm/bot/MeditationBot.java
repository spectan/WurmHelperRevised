package net.ildar.wurm.bot;

import com.wurmonline.client.renderer.PickableUnit;
import com.wurmonline.shared.constants.PlayerAction;
import net.ildar.wurm.WurmHelper;
import net.ildar.wurm.Utils;
import net.ildar.wurm.annotations.BotInfo;

import java.util.List;

@BotInfo(name = "Meditation", description =
        "Meditates on the carpet. Assumes that there are no restrictions on meditation skill.",
        abbreviation = "md")
public class MeditationBot extends Bot {
    private long lastRepair;
    private volatile long repairTimeout;
    private volatile int clicks = 3;
    private volatile boolean repairInitiated;
    private volatile int clicked;
    private static final int MAX_MEDITATION_ATTEMPTS = 60;

    public MeditationBot() {
        registerStaminaThresholdHandler(MeditationBot.InputKey.s);
        registerClicksHandler(MeditationBot.InputKey.c, () -> clicks, value -> clicks = value);
        registerInputHandler(MeditationBot.InputKey.rt, this::setRepairTimeout);
        repairTimeout = 60000;
        staminaThreshold = 0.5f;
    }

    @Override
    void describeSettings(List<String> lines) {
        lines.add("Rug repair timeout: " + Utils.formatDuration(repairTimeout));
    }

    @Override
    protected void work() throws Exception{
        PickableUnit pickableUnit = Utils.getField(WurmHelper.hud.getSelectBar(), "selectedUnit");
        if (pickableUnit == null || !pickableUnit.getHoverName().contains("meditation rug")) {
            Utils.consolePrint("Select a meditation rug (click it so it shows in the select bar), then start the bot again");
            deactivate();
            return;
        } else
            Utils.consolePrint(this.getClass().getSimpleName() + " will use " + pickableUnit.getHoverName() );
        long carpetId = pickableUnit.getId();
        registerEventProcessors();
        PlayerAction meditationAction = new PlayerAction("",(short) 384, PlayerAction.ANYTHING);
        while (isActive()) {
            waitOnPause();
            if (Math.abs(lastRepair - System.currentTimeMillis()) > repairTimeout) {
                repairInitiated = false;
                int count = 0;
                while(isActive() && !repairInitiated && count++ < 30) {
                    waitOnPause();
                    WurmHelper.hud.sendAction(PlayerAction.REPAIR, carpetId);
                    sleep(1000);
                }
                if (repairInitiated) {
                    lastRepair = System.currentTimeMillis();
                } else
                    Utils.consolePrint("Couldn't repair a meditation rug!");
            }
            clicked = 0;
            int attempts = 0;
            while(isActive() && clicked < clicks) {
                waitOnPause();
                if (hasStamina(staminaThreshold)) {
                    if (attempts++ >= MAX_MEDITATION_ATTEMPTS) {
                        Utils.consolePrint("Couldn't start meditating after " + MAX_MEDITATION_ATTEMPTS + " attempts!");
                        break;
                    }
                    WurmHelper.hud.sendAction(meditationAction, carpetId);
                }
                sleep(1000);
            }
            sleep(timeout);
        }
    }

    private void registerEventProcessors() {
        registerEventProcessor(message -> message.contains("You repair")
                || message.contains("You start repairing")
                || message.contains("doesn't need repairing")
                || message.contains("you will start repairing"), () -> repairInitiated = true);
        registerEventProcessor(message -> message.contains("You start meditating.")
                || message.contains("you will start meditating again."), () -> clicked++);
    }

    private void setRepairTimeout(String []input){
        Long value = parseDurationArg(input, MeditationBot.InputKey.rt, 100, Integer.MAX_VALUE);
        if (value == null)
            return;
        repairTimeout = value;
        reportSetting("Rug repair timeout", Utils.formatDuration(repairTimeout));
    }

    private enum InputKey implements Bot.InputKey {
        s("Stamina", Bot.STAMINA_DESCRIPTION + " Default 0.5 (50%)",
                "<threshold>"),
        c("Clicks", Bot.CLICKS_DESCRIPTION + " Default 3", "<clicks>"),
        rt("Repair Timeout", "Set how often the meditation rug is repaired. Default 1 min. " + Bot.DURATION_HINT, "<milliseconds>");

        private final KeyInfo keyInfo;

        InputKey(String fullName, String description, String usage, String... aliases) {
            keyInfo = new KeyInfo(fullName, description, usage, aliases);
        }

        @Override
        public KeyInfo keyInfo() {
            return keyInfo;
        }
    }
}
