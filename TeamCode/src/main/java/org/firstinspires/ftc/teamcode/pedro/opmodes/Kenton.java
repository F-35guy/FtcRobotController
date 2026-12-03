package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

import java.util.Locale;

/**
 * Main TeleOp OpMode for Driver Control.
 * Controls Mecanum Drivetrain with auto 50% power scaling when shooter is active,
 * Dual-Mode Shooter (Power vs RPM PID Control), and instant RPM-Gated Transfer feeding.
 */
@TeleOp(name = "Kenton TeleOp", group = "TeleOp")
public class Kenton extends OpMode {

    kentProgBoard board = new kentProgBoard();
    private final ElapsedTime transferTimer = new ElapsedTime();

    // Transfer cycle timing (in seconds) - used strictly for power-based feeding
    private static final double CYCLE_RUN_TIME = 1.0;
    private static final double CYCLE_PAUSE_TIME = 0.25;

    // Shooter Target Power: 40.0% (0.40 * 6000 RPM = 2400 RPM)
    double SHOOTER_POWER = 0.40;

    // RPM shooter settings (goBILDA 6000 RPM 1:1 motor)
    private static final double MAX_MOTOR_RPM = 6000.0;
    private static final double RPM_TOLERANCE_PERCENT = 0.035; // Must be at least 96.5% of target RPM

    // Button state trackers for toggle buttons
    boolean lastA = false;
    boolean shooterOn = false;
    boolean lastDpadDown = false;
    boolean rpmShooterOn = false;
    boolean lastRightStickButton = false;
    boolean halfSpeed = false;

    @Override
    public void init() {
        board.init(hardwareMap);

        shooterOn = false;
        rpmShooterOn = false;
        halfSpeed = false;
        lastA = false;
        lastDpadDown = false;
        lastRightStickButton = false;
        transferTimer.reset();

        board.stopShooter();

        telemetry.addData("Status", "Robot Initialized");
        telemetry.update();
    }

    @Override
    public void loop() {

        // ====================================
        // 1. SHOOTER CONTROLS
        // ====================================
        boolean currentA = gamepad2.a;
        boolean currentDpadDown = gamepad2.dpad_down;

        // Press Gamepad 2 A to toggle Power Shooter ON/OFF
        if (currentA && !lastA) {
            shooterOn = !shooterOn;
            if (shooterOn) {
                rpmShooterOn = false; // Disable RPM mode if Power mode activated
            }
        }
        lastA = currentA;

        // Press Gamepad 2 D-Pad Down to toggle RPM Target Shooter ON/OFF
        if (currentDpadDown && !lastDpadDown) {
            rpmShooterOn = !rpmShooterOn;
            if (rpmShooterOn) {
                shooterOn = false; // Disable Power mode if RPM mode activated
            }
        }
        lastDpadDown = currentDpadDown;

        // Target RPM calculated as percentage of MAX_MOTOR_RPM
        double targetRPM = SHOOTER_POWER * MAX_MOTOR_RPM;
        double actualRPM = board.getShooterRPM();

        if (rpmShooterOn) {
            board.shootRPM(targetRPM);
        } else if (shooterOn) {
            board.shootPower(SHOOTER_POWER);
        } else {
            board.stopShooter();
        }

        // Active state check for auto drive speed scaling
        boolean isShooterActive = shooterOn || rpmShooterOn;

        // ====================================
        // 2. DRIVE CONTROLS
        // ====================================
        boolean currentRightStickButton = gamepad1.right_stick_button;

        // Toggle manual half speed with Right Stick Button
        if (currentRightStickButton && !lastRightStickButton) {
            halfSpeed = !halfSpeed;
        }
        lastRightStickButton = currentRightStickButton;

        // Drive power drops to 50% (0.5) if manual half speed is toggled OR if shooter is active in either mode
        double driveScale = (halfSpeed || isShooterActive) ? 0.5 : 1.0;
        double strafe = -gamepad1.right_stick_x * driveScale;
        double turn = -gamepad1.left_stick_x * driveScale;
        double straight = gamepad1.right_stick_y * driveScale;

        board.move(straight, strafe, turn);
        if (straight == 0 && strafe == 0 && turn == 0) {
            board.move(0, 0, 0);
        }

        // ====================================
        // 3. INTAKE AND TRANSFER CONTROLS
        // ====================================
        double strength = gamepad2.right_trigger;
        double reverseIntake = gamepad2.left_trigger;

        boolean feed = gamepad2.right_bumper || gamepad2.x;
        boolean rpmFeed = gamepad2.left_bumper;

        double intakePower = 0.0;
        double transferPower = 0.0;
        double blockerPosition = 0.0;

        if (!feed) {
            transferTimer.reset();
        }

        // RPM-Based Feeding: Left Bumper held
        // Blocker STAYS UP (0.26) continuously while Left Bumper is held and RPM shooter is ON.
        // Feeds instantly as long as actual RPM is >= 96.5% of target RPM
        double minRpmThreshold = targetRPM * (1.0 - RPM_TOLERANCE_PERCENT);
        boolean readyToShoot = (actualRPM >= minRpmThreshold);

        if (rpmFeed && rpmShooterOn) {
            blockerPosition = 0.26; // Blocker stays open continuously

            if (readyToShoot) {
                transferPower = 0.35;
                intakePower = 0.10;
            }
        }
        // Power-Based Feeding: Right Bumper or X held (uses 1.25s cycle timer)
        else if (feed) {
            double cycleDuration = CYCLE_RUN_TIME + CYCLE_PAUSE_TIME;
            double elapsed = transferTimer.seconds();

            if (shooterOn) {
                blockerPosition = 0.26;
                double phase = elapsed % cycleDuration;
                if (phase < CYCLE_RUN_TIME) {
                    transferPower = 0.25;
                    intakePower = 0.10;
                }
            }
        }
        // Intake controls: Gamepad 1 A or Gamepad 2 Triggers
        else if (gamepad1.a || strength > 0.1 || gamepad1.right_trigger > 0.1) {
            intakePower = 1.0;
        }
        // Reverse intake: Left Trigger
        else if (reverseIntake > 0.1) {
            intakePower = -0.6;
        }
        // Manual transfer override: Gamepad 2 D-Pad Left
        else if (gamepad2.dpad_left) {
            transferPower = 0.25;
        }

        board.intake(intakePower);
        board.transfer(transferPower);
        board.transferBlock(blockerPosition);

        // ====================================
        // 4. TELEMETRY DISPLAY
        // ====================================
        telemetry.addData("Drive Power Scale", (driveScale * 100) + "%" + (isShooterActive ? " (Shooter Active Auto-50%)" : ""));
        telemetry.addData("Manual Half Speed", halfSpeed ? "YES" : "NO");
        telemetry.addData("Power Shooter (A)", shooterOn ? "ON" : "OFF");
        telemetry.addData("RPM Shooter (D-Pad Down)", rpmShooterOn ? "ON" : "OFF");
        telemetry.addData("Target RPM", targetRPM);
        telemetry.addData("Actual Shooter RPM", String.format(Locale.US, "%.0f RPM", actualRPM));
        telemetry.addData("Shooter Ready (>= 96.5%)", readyToShoot ? "YES - INSTANT FEED" : "NO - SPINNING UP");

        if (feed && shooterOn) {
            double elapsed = transferTimer.seconds();
            double cycleDuration = CYCLE_RUN_TIME + CYCLE_PAUSE_TIME;
            int currentCycle = (int) (elapsed / cycleDuration) + 1;
            boolean isRunning = (elapsed % cycleDuration) < CYCLE_RUN_TIME;
            telemetry.addData("Transfer State", "Power Cycle " + currentCycle + " (" + (isRunning ? "RUN" : "PAUSE") + ")");
        } else if (rpmFeed && rpmShooterOn) {
            telemetry.addData("Transfer State", readyToShoot ? "FEEDING (INSTANT)" : "WAITING FOR RPM");
        } else {
            telemetry.addData("Transfer State", "IDLE");
        }

        telemetry.update();
    }

    @Override
    public void stop() {
        // Stop all motors and return blocker servo to home position on stop
        board.stopShooter();
        board.move(0, 0, 0);
        board.intake(0);
        board.transfer(0);
        board.transferBlock(0);
    }
}
