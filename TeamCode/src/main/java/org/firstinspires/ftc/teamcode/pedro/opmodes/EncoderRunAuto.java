package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

import java.util.Locale;

@Autonomous(name = "Encoder Run Auto", group = "Autonomous")
public class EncoderRunAuto extends LinearOpMode {

    kentProgBoard board = new kentProgBoard();

    // Set shooter power to match TeleOp (0.383)
    private static final double AUTO_SHOOTER_POWER = 0.383;

    // Drive Wheel Diameter (96mm goBILDA mecanum wheels)
    private static final double WHEEL_DIAMETER_MM = 96.0;

    @Override
    public void runOpMode() throws InterruptedException {
        // Initialize hardware & IMU
        board.init(hardwareMap);

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        waitForStart();

        if (opModeIsActive()) {
            double targetRPM = AUTO_SHOOTER_POWER * kentProgBoard.MAX_MOTOR_RPM;

            telemetry.addData("Status", "Spinning up shooter");
            telemetry.update();

            // 1. Command shooter to spin up matching target RPM
            board.shootPercentageRPM(AUTO_SHOOTER_POWER);

            // 2. Wait until flywheel reaches at least 95% of target RPM
            ElapsedTime timer = new ElapsedTime();
            while (opModeIsActive() && board.getShooterRPM() < (targetRPM * 0.95) && timer.seconds() < 3.0) {
                telemetry.addData("Target RPM", targetRPM);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
                sleep(20);
            }

            // 3. Smooth Shot 1: Open blocker and run transfer
            telemetry.addData("Status", "Firing Shot 1");
            telemetry.update();
            board.transferBlock(0.26);

            ElapsedTime fireTimer = new ElapsedTime();
            while (opModeIsActive() && fireTimer.seconds() < 2.5) {
                double actualRPM = board.getShooterRPM();
                if (actualRPM >= (targetRPM * 0.88)) {
                    board.transfer(0.35); // Smooth continuous transfer power
                    board.intake(0.10);
                } else {
                    board.transfer(0);    // Only pause if severely bogged down
                    board.intake(0);
                }
                sleep(20);
            }

            // 4. Stop shooter and transfer completely
            board.transfer(0);
            board.intake(0);
            board.stopShooter();

            // Allow flywheel to coast down to a complete standstill so vibration stops
            telemetry.addData("Status", "Waiting for shooter flywheel to stop...");
            telemetry.update();
            sleep(500);

            // Zero the IMU on a stationary robot
            board.resetHeading();

            // 5. Drive forward using ENCODER ROTATIONS & IMU Heading PID (Holding 0.0°)
            telemetry.addData("Status", "Driving Forward (Encoder Locked)");
            telemetry.update();
            board.intake(0);

            // Move 7.0 inches backward (-0.5 power) holding 0.0° heading
            moveInchesPID(-0.5, 0.0, 0.0, 7.0, 0.02, 2.0);

            // 6. Turn Left to 90° using IMU
            telemetry.addData("Status", "Turning Left (Target 90°)");
            telemetry.update();

            ElapsedTime turnTimer = new ElapsedTime();
            while (opModeIsActive() && turnTimer.milliseconds() < 2500) {
                board.movePID(0.0, 0, 90.0, 0.03);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop turn
            sleep(300);          // Settle momentum

            // 7. Align / Strafe sideways holding 90.0° using Encoders
            telemetry.addData("Status", "Aligning / Strafing (Encoder Locked)");
            telemetry.update();

            // Strafe 9.5 inches right (+0.5 strafe power) holding 90.0° heading
            moveInchesPID(0.0, 0.5, 90.0, 9.5, 0.03, 2.0);

            // 8. Drive forward with intake running holding 90.0° using Encoders
            telemetry.addData("Status", "Driving & Intaking (Encoder Locked)");
            telemetry.update();

            // Drive 47.5 inches with intake running at 0.45 power
            board.intake(0.45);
            moveInchesPID(-0.8, 0.0, 90.0, 47.5, 0.02, 3.5);

            // Drive reverse 33.2 inches with intake running at 0.15 power
            board.intake(0.15);
            moveInchesPID(0.5, 0.0, 90.0, 33.2, 0.02, 3.0);
            board.intake(0);

            // Turn back to 0° heading
            ElapsedTime turnTimer2 = new ElapsedTime();
            while (opModeIsActive() && turnTimer2.milliseconds() < 1500) {
                board.movePID(0, 0, 0.0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0);
            sleep(300);

            // Drive 14.2 inches forward holding 0.0° heading
            board.intake(0.10);
            moveInchesPID(0.5, 0.0, 0.0, 14.2, 0.02, 2.0);
            board.intake(0);

            // 9. Second Shot: Smooth Firing
            board.shootPercentageRPM(AUTO_SHOOTER_POWER);

            ElapsedTime shootTimer = new ElapsedTime();
            while (opModeIsActive() && board.getShooterRPM() < (targetRPM * 0.95) && shootTimer.seconds() < 3.0) {
                telemetry.addData("Target RPM", targetRPM);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
                sleep(20);
            }

            telemetry.addData("Status", "Firing Shot 2");
            telemetry.update();
            board.transferBlock(0.26);

            ElapsedTime fireTimer2 = new ElapsedTime();
            while (opModeIsActive() && fireTimer2.seconds() < 2.5) {
                double actualRPM = board.getShooterRPM();
                if (actualRPM >= (targetRPM * 0.88)) {
                    board.transfer(0.35); // Smooth continuous transfer power
                    board.intake(0.25);
                } else {
                    board.transfer(0);    // Only pause if severely bogged down
                    board.intake(0);
                }
                sleep(20);
            }

            board.transfer(0);
            board.intake(0);
            board.stopShooter();
            board.resetHeading();
            board.transferBlock(0);

            // 10. Park/Leave Movements using Encoders (Inches)
            telemetry.addData("Status", "Parking (Encoder Movements)");
            telemetry.update();

            moveInchesPID(-0.5, 0.0, 0.0, 7.0, 0.02, 1.5);
            moveInchesPID(0.0, 0.5, 0.0, 47.5, 0.02, 3.5);
            moveInchesPID(-0.8, 0.0, 0.0, 59.3, 0.02, 4.0);
            moveInchesPID(0.0, 0.5, 0.0, 17.8, 0.02, 2.0);

            telemetry.addData("Status", "Finished");
            telemetry.update();
        }
    }

    /**
     * Converts inches on the field to motor revolutions for a 96mm goBILDA mecanum wheel.
     * 96mm wheel circumference = ~11.87 inches per revolution.
     */
    private double inchesToRotations(double inches) {
        double wheelCircumferenceInches = (WHEEL_DIAMETER_MM / 25.4) * Math.PI; // ~11.8737 inches
        return inches / wheelCircumferenceInches;
    }

    /**
     * Drives or strafes a specific distance in INCHES using motor encoders and IMU heading PID lock.
     * Example: moveInchesPID(-0.6, 0.0, 0.0, 24.0, 0.02, 3.0) drives 24 inches forward!
     */
    private void moveInchesPID(double straight, double strafe, double targetHeading, double distanceInches, double kP, double timeoutSec) {
        double deltaRotations = inchesToRotations(distanceInches);
        moveEncodersPID(straight, strafe, targetHeading, deltaRotations, kP, timeoutSec);
    }

    /**
     * Helper method that moves the robot using motor encoder rotations while locking IMU heading via PID.
     *
     * @param straight Forward/backward power
     * @param strafe Left/right strafe power
     * @param targetHeading Target IMU heading angle in degrees
     * @param deltaRotations Target motor rotations (e.g. 1.0 = 1 full motor revolution)
     * @param kP Proportional gain for IMU heading correction
     * @param timeoutSec Safety timeout in seconds
     */
    private void moveEncodersPID(double straight, double strafe, double targetHeading, double deltaRotations, double kP, double timeoutSec) {
        double startRotations = board.getMotorRotations();
        ElapsedTime timer = new ElapsedTime();

        while (opModeIsActive() && Math.abs(board.getMotorRotations() - startRotations) < deltaRotations && timer.seconds() < timeoutSec) {
            board.movePID(straight, strafe, targetHeading, kP);
            telemetry.addData("Heading", board.getHeading());
            telemetry.addData("Target Rotations", deltaRotations);
            telemetry.addData("Current Rotations", String.format(Locale.US, "%.2f", Math.abs(board.getMotorRotations() - startRotations)));
            telemetry.update();
        }

        board.move(0, 0, 0); // Stop drive motors
        sleep(250);          // Settle momentum
    }
}
