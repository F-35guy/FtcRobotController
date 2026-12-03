package org.firstinspires.ftc.teamcode.pedro.mechanisms;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

public class kentProgBoard {

    // ====================================
    // MOTOR & HARDWARE DECLARATIONS
    // ====================================
    private DcMotor RightRear;
    private DcMotor LeftRear;
    private DcMotor LeftFront;
    private DcMotor RightFront;

    private DcMotor transfer;
    private DcMotorEx shooter;
    private DcMotor intake;

    private Servo transferStop;
    private Servo IndicatorLight;

    private IMU imu;

    private double ticksPerRotation;

    // goBILDA 6000 RPM 1:1 motor
    // Encoder resolution: 28 ticks per revolution
    private static final double SHOOTER_TICKS_PER_REV = 28.0;
    public static final double MAX_MOTOR_RPM = 6000.0;

    // Optimized PIDF coefficients for fast RPM recovery when cycling pollen balls
    private static final PIDFCoefficients SHOOTER_PIDF = new PIDFCoefficients(15.0, 0.2, 0.0, 11.5);

    // ====================================
    // HARDWARE INITIALIZATION
    // ====================================
    public void init(HardwareMap hwMap) {

        // Right rear motor
        RightRear = hwMap.get(DcMotor.class, "rightRear");
        RightRear.setDirection(DcMotorSimple.Direction.FORWARD);
        RightRear.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        RightRear.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // Left rear motor
        LeftRear = hwMap.get(DcMotor.class, "leftRear");
        LeftRear.setDirection(DcMotorSimple.Direction.FORWARD);
        LeftRear.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        LeftRear.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // Left front motor
        LeftFront = hwMap.get(DcMotor.class, "leftFront");
        LeftFront.setDirection(DcMotorSimple.Direction.FORWARD);
        LeftFront.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        LeftFront.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // Right front motor
        RightFront = hwMap.get(DcMotor.class, "rightFront");
        RightFront.setDirection(DcMotorSimple.Direction.FORWARD);
        RightFront.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        RightFront.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // Transfer motor
        transfer = hwMap.get(DcMotor.class, "transfer");
        transfer.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        transfer.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // Shooter motor - tuned encoder PIDF RPM control
        shooter = hwMap.get(DcMotorEx.class, "shooter");
        shooter.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        shooter.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        shooter.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, SHOOTER_PIDF);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        shooter.setVelocity(0);

        // Intake motor
        intake = hwMap.get(DcMotor.class, "intake");
        intake.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        intake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // Blocker servo
        transferStop = hwMap.get(Servo.class, "Blocker");
        transferStop.setPosition(0);

        IndicatorLight = hwMap.get(Servo.class, "RPMLight");
        IndicatorLight.setPosition(1);

        // Initialize Control Hub IMU (Turned on edge: USB ports pointing UP)
        try {
            imu = hwMap.get(IMU.class, "imu");
            IMU.Parameters parameters = new IMU.Parameters(
                    new RevHubOrientationOnRobot(
                            RevHubOrientationOnRobot.LogoFacingDirection.RIGHT,
                            RevHubOrientationOnRobot.UsbFacingDirection.UP
                    )
            );
            imu.initialize(parameters);
            imu.resetYaw();
        } catch (Exception e) {
            imu = null;
        }

        // Drive encoder configuration
        ticksPerRotation = RightRear.getMotorType().getTicksPerRev();
    }

    // ====================================
    // IMU HEADING METHODS
    // ====================================
    public double getHeading() {
        if (imu == null) return 0.0;
        return imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
    }

    public void resetHeading() {
        if (imu != null) {
            imu.resetYaw();
        }
    }

    // ====================================
    // DRIVE CONTROLS (WITH IMU HEADING PID CORRECTION)
    // ====================================
    public void move(double straight, double strafe, double turn) {
        double lf = straight + turn - strafe;
        double lr = straight + turn + strafe;
        double rf = -straight + turn - strafe;
        double rr = -straight + turn + strafe;

        double maxPower = Math.max(
                1.0,
                Math.max(
                        Math.max(Math.abs(lf), Math.abs(lr)),
                        Math.max(Math.abs(rf), Math.abs(rr))
                )
        );

        LeftFront.setPower(lf / maxPower);
        LeftRear.setPower(lr / maxPower);
        RightFront.setPower(rf / maxPower);
        RightRear.setPower(rr / maxPower);
    }

    /**
     * Drives or strafes while using a P-controller on IMU heading to prevent rotation/drifting.
     * @param straight Forward/backward power
     * @param strafe Left/right strafe power
     * @param targetHeadingDeg Target angle in degrees (e.g. 0.0 for initial facing)
     * @param kP Proportional gain (typically 0.02 to 0.03)
     */
    public void movePID(double straight, double strafe, double targetHeadingDeg, double kP) {
        double currentHeading = getHeading();
        double error = targetHeadingDeg - currentHeading;

        // Wrap angle error to [-180, 180]
        while (error > 180) error -= 360;
        while (error < -180) error += 360;

        double turnCorrection = error * kP;

        // Clip turn correction to prevent overpowering
        turnCorrection = Math.max(-0.5, Math.min(0.5, turnCorrection));

        move(straight, strafe, turnCorrection);
    }

    // ====================================
    // TRANSFER MOTOR
    // ====================================
    public void transfer(double strength) {
        transfer.setPower(strength);
    }

    // ====================================
    // ENCODER-BASED SHOOTER RPM CONTROL
    // ====================================
    // Set shooter target speed in exact RPM
    public void shootRPM(double rpm) {
        double ticksPerSecond = rpm * SHOOTER_TICKS_PER_REV / 60.0;
        shooter.setVelocity(-ticksPerSecond);
    }

    /**
     * Spins the shooter targeting a percentage (0.0 to 1.0) of maximum 6000 RPM.
     * Example: shootPercentageRPM(0.465) targets 2790 RPM.
     */
    public void shootPercentageRPM(double powerPercentage) {
        double targetRPM = powerPercentage * MAX_MOTOR_RPM;
        shootRPM(targetRPM);
    }

    /**
     * Checks if actual shooter RPM is within a tolerance percentage of target RPM.
     * Example: isShooterAtRPM(2790, 0.025) checks if actual RPM is within ±2.5% of 2790 RPM.
     */
    public boolean isShooterAtRPM(double targetRPM, double tolerancePercent) {
        double actualRPM = getShooterRPM();
        double lowerBound = targetRPM * (1.0 - tolerancePercent);
        double upperBound = targetRPM * (1.0 + tolerancePercent);
        return (actualRPM >= lowerBound && actualRPM <= upperBound);
    }

    // Set shooter motor power as a percentage from 0.0 to 1.0.
    public void shootPower(double power) {
        shooter.setPower(-power);
    }

    // Get actual shooter RPM
    public double getShooterRPM() {
        double ticksPerSecond = shooter.getVelocity();
        double rpm = ticksPerSecond * 60.0 / SHOOTER_TICKS_PER_REV;
        return Math.abs(rpm);
    }

    // Stop the shooter
    public void stopShooter() {
        shooter.setVelocity(0);
    }

    // Raw shooter velocity in encoder ticks per second
    public double getVelocity() {
        return shooter.getVelocity();
    }

    // ====================================
    // INTAKE MOTOR
    // ====================================
    public void intake(double power) {
        intake.setPower(-power);
    }

    // ====================================
    // BLOCKER SERVO
    // ====================================
    public void transferBlock(double pos) {
        transferStop.setPosition(pos);
    }

    public void Light(double color) {
        IndicatorLight.setPosition(color);
    }

    // ====================================
    // SET ALL DRIVE MOTOR POWERS
    // ====================================
    public void setMotorSpeed(double speed) {
        RightRear.setPower(speed);
        LeftRear.setPower(speed);
        LeftFront.setPower(speed);
        RightFront.setPower(speed);
    }

    // ====================================
    // DRIVE ENCODER ROTATIONS
    // ====================================
    public double getMotorRotations() {
        if (ticksPerRotation == 0) {
            return 0;
        }
        return RightRear.getCurrentPosition() / ticksPerRotation;
    }
}
