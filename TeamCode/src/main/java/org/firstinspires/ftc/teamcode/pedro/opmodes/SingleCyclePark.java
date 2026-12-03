package org.firstinspires.ftc.teamcode.pedro.opmodes;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.mechanisms.kentProgBoard;

import java.util.Locale;

@Autonomous(name = "1 cycle park", group = "Autonomous")
public class SingleCyclePark extends LinearOpMode {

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

            // 2. Wait until flywheel reaches at least 95% of target RPM (Tuned PIDF reaches in ~0.4s)
            ElapsedTime timer = new ElapsedTime();
            while (opModeIsActive() && board.getShooterRPM() < (targetRPM * 0.95) && timer.seconds() < 1.5) {
                telemetry.addData("Target RPM", targetRPM);
                telemetry.addData("Actual RPM", board.getShooterRPM());
                telemetry.addData("Heading", board.getHeading());
                telemetry.update();
                sleep(15);
            }

            // 3. Trimmed Shot 1: Open blocker and run transfer for 1.6s (cycles all pollen balls)
            telemetry.addData("Status", "Firing Shot 1");
            telemetry.update();
            board.transferBlock(0.26);

            ElapsedTime fireTimer = new ElapsedTime();
            while (opModeIsActive() && fireTimer.seconds() < 1.6) {
                double actualRPM = board.getShooterRPM();
                if (actualRPM >= (targetRPM * 0.88)) {
                    board.transfer(0.35); // Smooth continuous transfer power
                    board.intake(0.10);
                } else {
                    board.transfer(0);    // Only pause if severely bogged down
                    board.intake(0);
                }
                sleep(15);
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

            // Move 7.0 inches backward (-0.5 power) holding 0.0° heading
            moveInchesPID(-0.5, 0.0, 0.0, 12.0, 0.02, 1.5);
            moveInchesPID(0,-.5,0,24,.02,1.5);
            moveInchesPID(-.5,0,0,108,.02,5);
            moveInchesPID(0,-.5,0,16,.02,1);

            board.move(0,0,0);

            // 6. Turn Left to 90° using IMU (Trimmed timeout to 1.2s)
            telemetry.addData("Status", "Turning Left (Target 90°)");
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