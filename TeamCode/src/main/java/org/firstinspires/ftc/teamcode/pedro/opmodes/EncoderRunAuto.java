package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

import java.util.Locale;

@Autonomous(name = "Pinpoint 2 cycle park", group = "Autonomous")
public class EncoderRunAuto extends LinearOpMode {

    kentProgBoard board = new kentProgBoard();

    // Set shooter power to match TeleOp (0.385)
    private static final double AUTO_SHOOTER_POWER = 0.386;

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
            while (opModeIsActive() && board.getShooterRPM() < (targetRPM * 0.95) && timer.seconds() < 1.3) {
                telemetry.addData("Target RPM", targetRPM);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
                sleep(15);
            }

            // 3. Firing Shot 1: Open blocker and run transfer with micro-delay between shots
            telemetry.addData("Status", "Firing Shot 1");
            telemetry.update();
            board.transferBlock(0.26);

            ElapsedTime fireTimer = new ElapsedTime();
            while (opModeIsActive() && fireTimer.seconds() < 5.1) {
                double actualRPM = board.getShooterRPM();
                if (actualRPM >= (targetRPM * 0.88)) {
                    board.transfer(0.50); // Feed ball
                    board.intake(0.10);
                    sleep(200);           // Run feed impulse
                    board.transfer(0);    // Micro-delay between shots
                    sleep(100);           // Barely 100ms pause between balls
                } else {
                    board.transfer(0);    // Pause if bogged down
                    board.intake(0);
                    sleep(15);
                }
            }

            // 4. Stop shooter and transfer completely
            board.transfer(0);
            board.intake(0);
            board.stopShooter();

            // Settle time for coast down
            sleep(300);

            // Zero the IMU on a stationary robot
            board.resetHeading();

            // 5. Drive forward using ENCODER ROTATIONS & IMU Heading PID (Holding 0.0°)
            telemetry.addData("Status", "Driving Forward (Encoder Locked)");
            telemetry.update();
            board.intake(0);

            // Move 8.0 inches backward (-0.5 power) holding 0.0° heading
            moveInchesPID(-0.5, 0.0, 0.0, 8.0, 0.02, 1.5);

            // 6. Turn Left to 90° using IMU
            telemetry.addData("Status", "Turning Left (Target 90°)");
            telemetry.update();

            ElapsedTime turnTimer = new ElapsedTime();
            while (opModeIsActive() && turnTimer.milliseconds() < 1600) {
                board.movePID(0.0, 0, 90.0, 0.03);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0); // Stop turn
            sleep(500);          // Settle momentum

            // 7. Align / Strafe sideways holding 90.0° using Encoders
            telemetry.addData("Status", "Aligning / Strafing (Encoder Locked)");
            telemetry.update();

            // 8. Drive forward with intake running holding 90.0° using Encoders
            telemetry.addData("Status", "Driving & Intaking (Encoder Locked)");
            telemetry.update();

            // Drive 50 inches with intake running at 0.45 power
            board.intake(0.45);
            moveInchesPID(-0.65, 0.35, 90.0, 65.0, 0.03, 4.0);

            // Drive reverse 50 inches with intake running at 0.15 power
            board.intake(0.15);
            moveInchesPID(0.65, -0.25, 90.0, 62.0, 0.02, 4.0);
            board.intake(0);

            // Turn back to 0° heading
            ElapsedTime turnTimer2 = new ElapsedTime();
            while (opModeIsActive() && turnTimer2.milliseconds() < 1500) {
                board.movePID(0, 0, 0.0, 0.02);
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
            }
            board.move(0, 0, 0);
            sleep(400);

            // Drive 8.2 inches forward holding 0.0° heading
            board.intake(0.10);
            moveInchesPID(0.6, 0.0, 0.0, 8.2, 0.02, 1.0);
            board.intake(0);

            // 9. Shot 2: Micro-delay between shots
            board.shootPercentageRPM(AUTO_SHOOTER_POWER);

            ElapsedTime shootTimer = new ElapsedTime();
            while (opModeIsActive() && board.getShooterRPM() < (targetRPM * 0.95) && shootTimer.seconds() < 1.5) {
                telemetry.addData("Target RPM", targetRPM);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
                sleep(15);
            }

            telemetry.addData("Status", "Firing Shot 2");
            telemetry.update();
            board.transferBlock(0.26);

            ElapsedTime fireTimer2 = new ElapsedTime();
            while (opModeIsActive() && fireTimer2.seconds() < 5.1) {
                double actualRPM = board.getShooterRPM();
                if (actualRPM >= (targetRPM * 0.88)) {
                    board.transfer(0.50); // Feed ball
                    board.intake(0.25);
                    sleep(200);           // Run feed impulse
                    board.transfer(0);    // Micro-delay between shots
                    sleep(100);           // Barely 100ms pause between balls
                } else {
                    board.transfer(0);    // Pause if bogged down
                    board.intake(0);
                    sleep(15);
                }
            }

            board.transfer(0);
            board.intake(0);
            board.stopShooter();
            board.resetHeading();
            board.transferBlock(0);

            // 10. Park/Leave Movements using Encoders
            telemetry.addData("Status", "Parking (Encoder Movements)");
            telemetry.update();

            moveInchesPID(-0.5, 0.0, 0.0, 12.0, 0.02, 1.2);
            sleep(200);
            moveInchesPID(0.0, 0.5, 0.0, 26.0, 0.02, 3.0);
            sleep(200);
            moveInchesPID(-0.5, 0.0, 0.0, 45.0, 0.02, 4.25);
            sleep(200);
            moveInchesPID(-0.5, 0.3, 0.0, 32.0, 0.02, 4.0);
            //sleep(200);

            telemetry.addData("Status", "Finished");
            telemetry.update();
        }
    }

    private double inchesToRotations(double inches) {
        double wheelCircumferenceInches = (WHEEL_DIAMETER_MM / 25.4) * Math.PI;
        return inches / wheelCircumferenceInches;
    }

    private void moveInchesPID(double straight, double strafe, double targetHeading, double distanceInches, double kP, double timeoutSec) {
        double deltaRotations = inchesToRotations(distanceInches);
        moveEncodersPID(straight, strafe, targetHeading, deltaRotations, kP, timeoutSec);
    }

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
        sleep(200);          // Settle momentum
    }
}
