package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

import java.util.Locale;

/**
 * Main TeleOp OpMode for Driver Control.
 * Controls Mecanum Drivetrain with auto 50% power scaling when shooter is active,
 * RPM PID Shooter Control, and instant RPM-Gated Transfer feeding.
 */
@TeleOp(name = "Everyone else TeleOp", group = "TeleOp")
public class NormalTele extends OpMode {

    kentProgBoard board = new kentProgBoard();

    // Shooter Target Power: 39.5% (0.395 * 6000 RPM = 2370 RPM)
    double SHOOTER_POWER = 0.395;

    // RPM shooter settings (goBILDA 6000 RPM 1:1 motor)
    private static final double MAX_MOTOR_RPM = 6000.0;
    private static final double RPM_TOLERANCE_PERCENT = 0.035; // Must be at least 96.5% of target RPM

    // Button state trackers for toggle buttons
    boolean lastA = false;
    boolean shooterOn = false;
    boolean lastRightStickButton = false;
    boolean halfSpeed = false;

    @Override
    public void init() {
        board.init(hardwareMap);

        shooterOn = false;
        halfSpeed = false;
        lastA = false;
        lastRightStickButton = false;

        board.stopShooter();

        telemetry.addData("Status", "Robot Initialized");
        telemetry.update();
    }

    @Override
    public void loop() {

        // ====================================
        // 1. SHOOTER CONTROLS (RPM PID CONTROL)
        // ====================================
        boolean currentA = gamepad2.a || gamepad2.dpad_down;

        // Press Gamepad 2 A or D-Pad Down to toggle Shooter ON/OFF
        if (currentA && !lastA) {
            shooterOn = !shooterOn;
        }
        lastA = currentA;

        // Target RPM calculated as percentage of MAX_MOTOR_RPM
        double targetRPM = SHOOTER_POWER * MAX_MOTOR_RPM;
        double actualRPM = board.getShooterRPM();

        if (shooterOn) {
            board.shootRPM(targetRPM);
        } else {
            board.stopShooter();
        }

        // Active state check for auto drive speed scaling
        boolean isShooterActive = shooterOn;

        // ====================================
        // 2. DRIVE CONTROLS
        // ====================================
        boolean currentRightStickButton = gamepad1.right_stick_button;

        // Toggle manual half speed with Right Stick Button
        if (currentRightStickButton && !lastRightStickButton) {
            halfSpeed = !halfSpeed;
        }
        lastRightStickButton = currentRightStickButton;

        // Drive power drops to 50% (0.5) if manual half speed is toggled OR if shooter is active
        double driveScale = (halfSpeed || isShooterActive) ? 0.5 : 1.0;
        double strafe = -gamepad1.left_stick_x * driveScale;
        double turn = -gamepad1.right_stick_x * driveScale;
        double straight = gamepad1.left_stick_y * driveScale;

        board.move(straight, strafe, turn);
        if (straight == 0 && strafe == 0 && turn == 0) {
            board.move(0, 0, 0);
        }

        // ====================================
        // 3. INTAKE AND TRANSFER CONTROLS
        // ====================================
        double strength = gamepad2.right_trigger;
        double reverseIntake = gamepad2.left_trigger;

        boolean feed = gamepad2.right_bumper || gamepad2.x || gamepad2.left_bumper;

        double intakePower = 0.0;
        double transferPower = 0.0;
        double blockerPosition = 0.0;

        // Check if shooter is ready (>= 96.5% of target RPM)
        double minRpmThreshold = targetRPM * (1.0 - RPM_TOLERANCE_PERCENT);
        boolean readyToShoot = shooterOn && (actualRPM >= minRpmThreshold);

        // Feeding: Bumper or X held while shooter is ON and at target RPM
        if (feed && isShooterActive) {
            blockerPosition = 0.26; // Open blocker immediately when feed button is held

            if (readyToShoot) {
                transferPower = 0.75; // Fast crisp transfer feed at 75%
                intakePower = 0.20;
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
            transferPower = 0.75;
        }

        board.intake(intakePower);
        board.transfer(transferPower);
        board.transferBlock(blockerPosition);

        // ====================================
        // 4. TELEMETRY DISPLAY
        // ====================================
        telemetry.addData("Drive Power Scale", (driveScale * 100) + "%" + (isShooterActive ? " (Shooter Active Auto-50%)" : ""));
        telemetry.addData("Manual Half Speed", halfSpeed ? "YES" : "NO");
        telemetry.addData("Shooter (RPM Control)", shooterOn ? "ON" : "OFF");
        telemetry.addData("Target RPM", targetRPM);
        telemetry.addData("Actual Shooter RPM", String.format(Locale.US, "%.0f RPM", actualRPM));
        telemetry.addData("Shooter Ready (>= 96.5%)", readyToShoot ? "YES - FEEDING" : "NO - SPINNING UP");

        if (feed && isShooterActive) {
            telemetry.addData("Transfer State", readyToShoot ? "FEEDING (75%)" : "WAITING FOR RPM");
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
